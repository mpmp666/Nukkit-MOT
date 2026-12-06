package cn.nukkit.network.protocol.v014;

import cn.nukkit.Server;
import cn.nukkit.inventory.CraftingRecipe;
import cn.nukkit.inventory.ShapedRecipe;
import cn.nukkit.inventory.ShapelessRecipe;
import cn.nukkit.item.Item;
import cn.nukkit.utils.BinaryStream;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * The recipe book sent to legacy clients in a CraftingDataPacket.
 *
 * <p><b>Data source (ground truth):</b> one PM-format data file per
 * profile, bundled in the jar. The 0.14 book is {@code /recipes014.json}
 * — a verbatim copy of MPMPESCore's (PocketMine-MP lineage)
 * {@code src/pocketmine/resources/recipes.json}, the recipe data PM serves
 * to protocol-70 clients. The 0.15 book is {@code /recipes015.json}: the
 * same 338 PM entries plus the four recipes 0.15 added, in the same PM
 * JSON shape — piston and sticky piston, observer, and lead (x2), taken
 * from the Nukkit-Retro recipe table (the lineage this port's id tables
 * come from) and cross-checked against the genuine 0.15.10 client, whose
 * binary carries the PistonBlock / ObserverBlock / HorseArmorItem /
 * LeadItem / NameTagItem registrations. Horse armor and name tags have
 * no recipe in 0.15 (loot-only, then and now), and the leather horse
 * armor recipe found in modern tables postdates 0.15 by years, so none
 * is included. PM's own loader rules are replicated exactly:
 * shaped (type 1) and shapeless (type 0) entries register only when they
 * have exactly one result item; furnace (type 2) and furnace-data
 * (type 3) entries register as-is; any other type (the file's lone type-5
 * stub) is not registered. On top of that, the profile safety gate below
 * is applied item by item.
 *
 * <p><b>Encoding</b> follows PM's protocol-70 CraftingDataPacket:
 * big-endian int32 entry count, each entry framed as
 * [int32 type][int32 length][body], big-endian legacy slots, recipe UUIDs,
 * trailing cleanRecipes byte.
 *
 * <p><b>Safety gate (whole-entry filtering):</b> a recipe is sent only if
 * every item it references — all ingredients and the result — exists in
 * the profile's item set. A single unknown item drops the WHOLE recipe.
 * Per-slot substitution (the chunk/container downgrade strategy) is
 * expressly not used here: an unknown item inside a recipe table entry
 * crashes 0.14 clients when the crafting UI refreshes (null instance
 * dereference, reproduced in the Oracle poison-recipe matrix), and a
 * silently emptied ingredient would corrupt the recipe's meaning. PM's
 * data is 0.14-native, so the gate is expected to drop nothing; it runs
 * anyway because the book must stay safe if the data file ever changes,
 * and because the same mechanism serves future profiles whose data is
 * not native to the client family.
 *
 * <p><b>Server-side validation:</b> shaped/shapeless entries are built as
 * real recipe objects with deterministic UUIDs (name-based, from the
 * recipe content) and kept in {@link #BY_UUID}; the legacy crafting-event
 * processor falls back to this registry, so a client's crafting request
 * resolves to the exact recipe object it was sent. The recipes are NOT
 * registered into the server's modern CraftingManager — modern clients
 * keep their own recipe lists untouched. (MOT's own modern registry was
 * tried first and rejected: 1,878 of its entries pass the item filter —
 * per-variant expansions and post-0.14 mechanics in 0.14 clothing — and
 * the real 0.14 client aborts with std::bad_alloc digesting a table that
 * size; the game was built for the ~335-entry table PM serves.)
 */
public final class LegacyRecipeBook {

    private static final int ENTRY_SHAPELESS = 0;
    private static final int ENTRY_SHAPED = 1;
    private static final int ENTRY_FURNACE = 2;
    private static final int ENTRY_FURNACE_DATA = 3;

    private static final Map<String, byte[]> CACHE = new ConcurrentHashMap<>();
    private static final Map<UUID, CraftingRecipe> BY_UUID = new ConcurrentHashMap<>();
    private static final Map<String, List<CraftingRecipe>> RECIPES = new ConcurrentHashMap<>();

    private LegacyRecipeBook() {
    }

    /** The full CraftingDataPacket payload (after the packet id byte). */
    public static byte[] payloadFor(LegacyVersionProfile profile) {
        return CACHE.computeIfAbsent(profile.key(), key -> build(profile));
    }

    /** The book's shaped/shapeless recipe object for a UUID, or null. */
    public static CraftingRecipe findRecipe(LegacyVersionProfile profile, UUID id) {
        payloadFor(profile); // ensure built
        return BY_UUID.get(id);
    }

    /**
     * The book's shaped/shapeless recipes in data order (furnace entries
     * excluded: they are not crafting-grid recipes). Used by the legacy
     * crafting fallback that matches a request by result + ingredients
     * when its UUID is not in the registry.
     */
    public static List<CraftingRecipe> recipes(LegacyVersionProfile profile) {
        payloadFor(profile); // ensure built
        return RECIPES.getOrDefault(profile.key(), List.of());
    }

    private static Item itemOf(JsonObject o) {
        int damage = o.get("Damage").getAsInt();
        return Item.get(o.get("ID").getAsInt(), damage, o.get("Count").getAsInt());
    }

    private static boolean allKnown(LegacyVersionProfile profile, List<Item> items) {
        for (Item item : items) {
            if (item == null || item.getId() == 0) {
                continue; // air cells are structural, not references
            }
            if (!profile.isItemKnown(item.getId())) {
                return false;
            }
        }
        return true;
    }

    private static UUID uuidFor(String signature) {
        return UUID.nameUUIDFromBytes(signature.getBytes(StandardCharsets.UTF_8));
    }

    private static byte[] build(LegacyVersionProfile profile) {
        String resource = "0.15".equals(profile.key()) ? "/recipes015.json" : "/recipes014.json";
        JsonArray root;
        try (InputStream in = LegacyRecipeBook.class.getResourceAsStream(resource)) {
            if (in == null) {
                Server.getInstance().getLogger().error("[legacy014] " + resource + " resource missing; legacy clients get an empty recipe book");
                return new BinaryStream() {{ putInt(0); putByte((byte) 1); }}.getBuffer();
            }
            root = JsonParser.parseReader(new InputStreamReader(in, StandardCharsets.UTF_8)).getAsJsonArray();
        } catch (Exception e) {
            Server.getInstance().getLogger().error("[legacy014] failed to load " + resource, e);
            return new BinaryStream() {{ putInt(0); putByte((byte) 1); }}.getBuffer();
        }

        List<byte[]> entries = new ArrayList<>();
        List<Integer> entryTypes = new ArrayList<>();
        List<CraftingRecipe> bookRecipes = new ArrayList<>();
        int jsonTotal = root.size();
        int droppedUnknownItem = 0;
        int skippedLoaderRule = 0;
        int shapedCount = 0, shapelessCount = 0, furnaceCount = 0;
        List<String> droppedExamples = new ArrayList<>();

        for (JsonElement el : root) {
            JsonObject r = el.getAsJsonObject();
            int type = r.get("Type").getAsInt();
            if (type == 0 || type == 1) {
                JsonArray results = r.getAsJsonArray("Result");
                if (results.size() != 1) { // PM loader: single-result only
                    skippedLoaderRule++;
                    continue;
                }
                Item result = itemOf(results.get(0).getAsJsonObject());
                List<Item> ingredients = new ArrayList<>();
                for (JsonElement ie : r.getAsJsonArray("Ingredients")) {
                    ingredients.add(itemOf(ie.getAsJsonObject()));
                }
                List<Item> check = new ArrayList<>(ingredients);
                check.add(result);
                if (!allKnown(profile, check)) {
                    droppedUnknownItem++;
                    if (droppedExamples.size() < 8) droppedExamples.add(String.valueOf(result.getId()));
                    continue;
                }
                BinaryStream body = new BinaryStream();
                if (type == 1) {
                    int width = r.get("Width").getAsInt();
                    int height = r.get("Height").getAsInt();
                    // Build the MOT recipe object (shape strings + char map)
                    // from the flat row-major grid, PM JSON layout.
                    Map<String, Character> charByItem = new LinkedHashMap<>();
                    Map<Character, Item> charMap = new HashMap<>();
                    String[] shape = new String[height];
                    char next = 'a';
                    for (int y = 0; y < height; y++) {
                        StringBuilder row = new StringBuilder();
                        for (int x = 0; x < width; x++) {
                            Item cell = ingredients.get(y * width + x);
                            if (cell.getId() == 0) {
                                row.append(' ');
                            } else {
                                String k = cell.getId() + ":" + cell.getDamage();
                                Character c = charByItem.get(k);
                                if (c == null) {
                                    c = next++;
                                    charByItem.put(k, c);
                                    charMap.put(c, cell);
                                }
                                row.append(c.charValue());
                            }
                        }
                        shape[y] = row.toString();
                    }
                    // Pad the pattern to a square before registering: the
                    // shaped writer below walks the grid in PM's crossed
                    // loop order, which silently drops cells of non-square
                    // recipes (a 1x2 stick recipe went on the wire as
                    // [planks, AIR], so clients only ever saw one plank).
                    // PM registers its recipes pre-padded for the same
                    // reason. Padding changes neither the ingredient
                    // multiset nor requiresCraftingTable() (a dimension
                    // of 3 already implies the table).
                    int side = Math.max(width, height);
                    String[] paddedShape = new String[side];
                    for (int y = 0; y < side; y++) {
                        String row = y < height ? shape[y] : "";
                        paddedShape[y] = row + " ".repeat(side - row.length());
                    }
                    ShapedRecipe recipe = new ShapedRecipe(result, paddedShape, charMap, new ArrayList<>());
                    UUID id = uuidFor("shaped|" + result.getId() + ":" + result.getDamage() + ":" + result.getCount()
                            + "|" + width + "x" + height + "|" + signatureOf(ingredients));
                    recipe.setId(id);
                    BY_UUID.put(id, recipe);
                    bookRecipes.add(recipe);

                    body.putInt(recipe.getWidth());
                    body.putInt(recipe.getHeight());
                    // PocketMine-MP's exact loop order (its writer iterates
                    // the first bound over the width). The recipe is
                    // square-padded, so every pattern cell is in range and
                    // padding cells read back as air.
                    for (int z = 0; z < recipe.getWidth(); ++z) {
                        for (int x = 0; x < recipe.getHeight(); ++x) {
                            Legacy014Codec.putSlot(body, recipe.getIngredient(x, z));
                        }
                    }
                    body.putInt(1);
                    Legacy014Codec.putSlot(body, result);
                    body.putUUID(id);
                    entries.add(body.getBuffer());
                    entryTypes.add(ENTRY_SHAPED);
                    shapedCount++;
                } else {
                    ShapelessRecipe recipe = new ShapelessRecipe(result, ingredients);
                    UUID id = uuidFor("shapeless|" + result.getId() + ":" + result.getDamage() + ":" + result.getCount()
                            + "|" + signatureOf(ingredients));
                    recipe.setId(id);
                    BY_UUID.put(id, recipe);
                    bookRecipes.add(recipe);

                    body.putInt(ingredients.size());
                    for (Item item : ingredients) {
                        Legacy014Codec.putSlot(body, item);
                    }
                    body.putInt(1);
                    Legacy014Codec.putSlot(body, result);
                    body.putUUID(id);
                    entries.add(body.getBuffer());
                    entryTypes.add(ENTRY_SHAPELESS);
                    shapelessCount++;
                }
            } else if (type == 2 || type == 3) {
                JsonObject resultObj = r.getAsJsonObject("Result");
                Item result = itemOf(resultObj);
                Item input;
                if (type == 2) {
                    input = Item.get(r.get("Ingredients").getAsInt(), 0, 1);
                } else {
                    JsonObject inObj = r.getAsJsonObject("Ingredients");
                    input = Item.get(inObj.get("ID").getAsInt(), inObj.get("Damage").getAsInt(), 1);
                }
                List<Item> check = new ArrayList<>();
                check.add(input);
                check.add(result);
                if (!allKnown(profile, check)) {
                    droppedUnknownItem++;
                    if (droppedExamples.size() < 8) droppedExamples.add(String.valueOf(result.getId()));
                    continue;
                }
                BinaryStream body = new BinaryStream();
                if (type == 3) {
                    body.putInt((input.getId() << 16) | (input.getDamage() & 0xffff));
                    Legacy014Codec.putSlot(body, result);
                    entries.add(body.getBuffer());
                    entryTypes.add(ENTRY_FURNACE_DATA);
                } else {
                    body.putInt(input.getId());
                    Legacy014Codec.putSlot(body, result);
                    entries.add(body.getBuffer());
                    entryTypes.add(ENTRY_FURNACE);
                }
                furnaceCount++;
            } else {
                skippedLoaderRule++; // PM loader's default branch (type 5 stub)
            }
        }

        RECIPES.put(profile.key(), List.copyOf(bookRecipes));

        BinaryStream payload = new BinaryStream();
        payload.putInt(entries.size());
        for (int i = 0; i < entries.size(); i++) {
            payload.putInt(entryTypes.get(i));
            payload.putInt(entries.get(i).length);
            payload.put(entries.get(i));
        }
        payload.putByte((byte) 1); // cleanRecipes

        Server.getInstance().getLogger().info("[legacy014] recipe book (profile " + profile.key() + "): PM data "
                + jsonTotal + " entries, sent " + entries.size()
                + " (shaped " + shapedCount + ", shapeless " + shapelessCount + ", furnace " + furnaceCount + ")"
                + ", dropped " + droppedUnknownItem + " (item outside the " + profile.key() + " set)"
                + ", skipped " + skippedLoaderRule + " (PM loader rules)"
                + (droppedExamples.isEmpty() ? "" : "; dropped results e.g. " + droppedExamples));
        return payload.getBuffer();
    }

    private static String signatureOf(List<Item> items) {
        StringBuilder sb = new StringBuilder();
        for (Item item : items) {
            sb.append(item.getId()).append(':').append(item.getDamage()).append(':').append(item.getCount()).append(',');
        }
        return sb.toString();
    }
}
