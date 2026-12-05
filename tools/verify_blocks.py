#!/usr/bin/env python3
"""Compare a running dev server's world with a prediction file from tools/expect.sh, over RCON.

Input lines:
  "D namespace:dimension"   first line: the dimension all other lines are about (default: the overworld)
  "x y z oldBlockId meta"   block check (meta may be missing = 0)
  "B x z namespace:biome"   biome check at y 70
  "S x y z Mob"             mob spawner with that 1.5.2 entity name
  "C x y z n [v]"           chest or dispenser with n filled slots ([v]: of them v with vanilla items; the items of mods
                            that are not ported yet stay out, so v..n slots are right)
  "E x y z Kind"            entity of a structure (Villager, Witch, MinecartChest) within 48 blocks of that place
Needs enable-rcon=true, rcon.password=hexxit, rcon.port=25575 (or $RCON_PORT) in run/server/server.properties.

Springs start to flow once their chunk is live, as in 1.5.2. Flowing (not source) water or lava where the
prediction has something else is therefore counted separately and is not a difference.

Usage:  python3 tools/verify_blocks.py expect.txt
"""
import os, sys, time
sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
from rcon import packet
import socket

SIMPLE = {0: 'air', 1: 'stone', 2: 'grass_block', 3: 'dirt', 4: 'cobblestone', 7: 'bedrock',
          8: 'water[level=0]', 9: 'water[level=0]', 10: 'lava[level=0]', 11: 'lava[level=0]', 12: 'sand', 13: 'gravel',
          14: 'gold_ore', 15: 'iron_ore', 16: 'coal_ore', 21: 'lapis_ore', 32: 'dead_bush',
          37: 'dandelion', 38: 'poppy', 39: 'brown_mushroom', 40: 'red_mushroom', 48: 'mossy_cobblestone', 49: 'obsidian',
          30: 'cobweb', 46: 'tnt', 47: 'bookshelf', 52: 'spawner', 58: 'crafting_table', 70: 'stone_pressure_plate',
          72: 'oak_pressure_plate', 85: 'oak_fence', 101: 'iron_bars', 102: 'glass_pane', 56: 'diamond_ore', 73: 'redstone_ore', 79: 'ice', 80: 'snow_block', 81: 'cactus', 82: 'clay',
          83: 'sugar_cane', 110: 'mycelium', 111: 'lily_pad', 129: 'emerald_ore', 103: 'melon',
          51: 'fire', 87: 'netherrack', 88: 'soul_sand', 89: 'glowstone', 112: 'nether_bricks', 113: 'nether_brick_fence',
          153: 'nether_quartz_ore',
          # lamps, torches, rails, plates, hoppers: whether they are lit or powered is left to the game
          19: 'sponge', 20: 'glass', 22: 'lapis_block', 25: 'note_block', 36: 'air', 41: 'gold_block', 42: 'iron_block',
          45: 'bricks', 57: 'diamond_block', 74: 'redstone_ore[lit=true]', 90: 'nether_portal[axis=x]', 95: 'chest',
          116: 'enchanting_table', 119: 'end_portal', 121: 'end_stone', 122: 'dragon_egg', 123: 'redstone_lamp',
          124: 'redstone_lamp', 133: 'emerald_block', 137: 'command_block', 138: 'beacon', 147: 'light_weighted_pressure_plate',
          148: 'heavy_weighted_pressure_plate', 151: 'daylight_detector', 152: 'redstone_block'}
MODS = {2002: 'betterdungeons:spawner', 254: 'extrabiomesxl:red_rock', 255: 'extrabiomesxl:cracked_sand', 1552: 'wildcaves3:bone_pile', 2011: 'hexxitgear:hexbiscus',
        1004: 'artifice:basalt', 1005: 'artifice:marble',
        # Dimensional Doors: rifts of the rift clusters and gateways
        1113: 'dimdoors:rift',
        # qCraft: quantum ore (CoFH World template QOre)
        2373: 'quantumcraft:quantum_ore',
        # ChocoCraft: wild gysahl greens (WorldGenGysahls)
        1101: 'chococraft:gysahl_green',
        # LegendGear: mystic shrubs (ShrubGenerator), bomb flowers (BombFlowerGenerator)
        1182: 'legendgear:mystic_shrub', 1176: 'legendgear:bomb_flower',
        # Falling Meteors: underground meteor ore
        1210: 'meteors:meteor_ore',
        # Project Zulu (ZuluPlants, ZuluGear, ZuluWorld OldBlockStates): blocks without states that matter here
        952: 'projectzulu:campfire', 953: 'projectzulu:coconut', 954: 'projectzulu:creeper_blossom', 955: 'projectzulu:jasper',
        956: 'projectzulu:limited_mob_spawner', 957: 'projectzulu:mob_head', 960: 'projectzulu:palm_leaves',
        961: 'projectzulu:palm_log[axis=y]', 962: 'projectzulu:palm_planks', 963: 'projectzulu:palm_sapling', 965: 'projectzulu:palm_stairs',
        966: 'projectzulu:quicksand', 967: 'projectzulu:spikes', 969: 'projectzulu:tumbleweed', 970: 'projectzulu:universal_flower_pot',
        971: 'projectzulu:watered_dirt'}
# Wild Caves 3: one block per metadata value
PIECES = ['stalactite_1', 'stalactite_2', 'stalactite_3', 'stalactite_4', 'stalactite_connection_1', 'stalactite_connection_2',
          'stalactite_connection_3', 'stalactite_connection_4', 'stalactite_end', 'stalagmite_end', 'stalagmite_1', 'stalagmite_2',
          'stalagmite_3']
WILDCAVES = {1554: PIECES, 1553: ['sandstone_' + p for p in PIECES], 1550: ['icicle_1', 'icicle_2', 'icicle_3'],
             1551: ['glowcap_1', 'glowcap_2', 'glowcap_3', 'gloweed', 'glowcap_4_top', 'glowcap_4_bottom', 'iceshroom_1', 'iceshroom_2',
                    'iceshroom_3', 'iceshroom_4']}
SKULLS = ['skeleton_skull', 'wither_skeleton_skull', 'zombie_head', 'player_head', 'creeper_head']
WOOD = ['oak', 'spruce', 'birch', 'jungle']
FACING = ['south', 'west', 'north', 'east']
MOBS = {'TwilightForest.Wild Boar': 'twilightforest:wild_boar', 'TwilightForest.Bighorn Sheep': 'twilightforest:bighorn_sheep', 'TwilightForest.Wild Deer': 'twilightforest:wild_deer', 'TwilightForest.Penguin': 'twilightforest:penguin', 'TwilightForest.Tiny Bird': 'twilightforest:tiny_bird', 'TwilightForest.Forest Squirrel': 'twilightforest:squirrel', 'TwilightForest.Forest Bunny': 'twilightforest:bunny', 'TwilightForest.Forest Raven': 'twilightforest:raven', 'TwilightForest.Questing Ram': 'twilightforest:quest_ram', 'TwilightForest.Firefly': 'twilightforest:firefly', 'TwilightForest.Redcap': 'twilightforest:redcap', 'TwilightForest.Swarm Spider': 'twilightforest:swarm_spider', 'TwilightForest.Skeleton Druid': 'twilightforest:skeleton_druid', 'TwilightForest.Hostile Wolf': 'twilightforest:hostile_wolf', 'TwilightForest.Twilight Wraith': 'twilightforest:wraith', 'TwilightForest.Hedge Spider': 'twilightforest:hedge_spider', 'TwilightForest.Twilight Kobold': 'twilightforest:kobold', 'TwilightForest.Mosquito Swarm': 'twilightforest:mosquito_swarm', 'TwilightForest.Death Tome': 'twilightforest:death_tome', 'TwilightForest.Minotaur': 'twilightforest:minotaur', 'TwilightForest.Fire Beetle': 'twilightforest:fire_beetle', 'TwilightForest.Slime Beetle': 'twilightforest:slime_beetle', 'TwilightForest.Pinch Beetle': 'twilightforest:pinch_beetle', 'TwilightForest.Maze Slime': 'twilightforest:maze_slime', 'TwilightForest.Redcap Sapper': 'twilightforest:redcap_sapper', 'TwilightForest.Mist Wolf': 'twilightforest:mist_wolf', 'TwilightForest.King Spider': 'twilightforest:king_spider', 'TwilightForest.Mini Ghast': 'twilightforest:mini_ghast', 'TwilightForest.Tower Ghast': 'twilightforest:tower_ghast', 'TwilightForest.Tower Golem': 'twilightforest:tower_golem', 'TwilightForest.Tower Termite': 'twilightforest:tower_termite', 'TwilightForest.Redscale Broodling': 'twilightforest:tower_broodling', 'TwilightForest.Block&Chain Goblin': 'twilightforest:block_goblin', 'TwilightForest.Helmet Crab': 'twilightforest:helmet_crab',  # Twilight Forest (TFEntities)
        
        'Skeleton': 'minecraft:skeleton', 'Zombie': 'minecraft:zombie', 'Spider': 'minecraft:spider',
        'CaveSpider': 'minecraft:cave_spider', 'Silverfish': 'minecraft:silverfish', 'Blaze': 'minecraft:blaze',
        'Creeper': 'minecraft:creeper',
        # Better Dungeons: its mobs since Teil 13 (BDEntityIds.registerOldNames); names of the templates that match no
        # mob of the mod keep the stand-ins of betterdungeons.BetterDungeons
        'BetterDungeons.Pirate': 'betterdungeons:pirate', 'BetterDungeons.Dwarf': 'betterdungeons:dwarf',
        'BetterDungeons.Goblin': 'betterdungeons:goblin', 'BetterDungeons.SnowGoblin': 'betterdungeons:snow_goblin',
        'BetterDungeons.ArmoredEnderman': 'betterdungeons:armored_enderman', 'BetterDungeons.triton': 'minecraft:drowned',
        'BetterDungeons.OgreArmored': 'betterdungeons:ogre_armored', 'BetterDungeons.minotaurArmored': 'minecraft:zombie',
        'BetterDungeons.GremlinArmored': 'minecraft:zombie',
        # Project Zulu: spawners of the labyrinth (ZuluWorld)
        'ProjectZulu|Core.Minotaur': 'projectzulu:minotaur', 'ProjectZulu|Core.Haunted Armor': 'projectzulu:haunted_armor'}
ENTITIES = {'Villager': 'minecraft:villager', 'Witch': 'minecraft:witch', 'MinecartChest': 'minecraft:chest_minecart',
            'Painting': 'minecraft:painting', 'ItemFrame': 'minecraft:item_frame', 'Item': 'minecraft:item',
            'Mob:Cow': 'minecraft:cow', 'Mob:Pig': 'minecraft:pig', 'Mob:Zombie': 'minecraft:zombie', 'Mob:Skeleton': 'minecraft:skeleton',
            'Mob:Minecart': 'minecraft:minecart', 'Mob:Sheep': 'minecraft:sheep', 'Mob:Chicken': 'minecraft:chicken',
            # Better Dungeons bosses of the boss blocks and the ice caves (betterdungeons.mob)
            'Mob:BetterDungeons.IceBull': 'betterdungeons:ice_bull', 'Mob:BetterDungeons.SlimeBoss': 'betterdungeons:slime_boss',
            'Mob:BetterDungeons.TurtleBoss': 'betterdungeons:turtle_boss', 'Mob:BetterDungeons.SpiderBoss': 'betterdungeons:spider_boss',
            'Mob:BetterDungeons.Monking': 'betterdungeons:monking',
            # Ruins (end crystals of the templates) and the Battle Towers golem of each tower type
            'Mob:EnderCrystal': 'minecraft:end_crystal',
            **{f'Mob:BattleTowers.Battletower Golem#{t}': 'battletowers:golem' for t in range(7)},
            # Project Zulu: mimics in dead ends, haunted armour on cemeteries (ZuluStructureContent)
            'Mob:TwilightForest.Questing Ram@13': 'twilightforest:quest_ram',
            'Mob:TwilightForest.Minoshroom@7': 'twilightforest:minoshroom',  # Teil 24f
            **{f'Mob:TwilightForest.{n}': f'twilightforest:{i}' for i, n in [('wild_boar', 'Wild Boar'), ('bighorn_sheep', 'Bighorn Sheep'), ('wild_deer', 'Wild Deer'), ('penguin', 'Penguin'), ('tiny_bird', 'Tiny Bird'), ('squirrel', 'Forest Squirrel'), ('bunny', 'Forest Bunny'), ('raven', 'Forest Raven'), ('quest_ram', 'Questing Ram'), ('firefly', 'Firefly'), ('redcap', 'Redcap'), ('swarm_spider', 'Swarm Spider'), ('skeleton_druid', 'Skeleton Druid'), ('hostile_wolf', 'Hostile Wolf'), ('wraith', 'Twilight Wraith'), ('hedge_spider', 'Hedge Spider'), ('kobold', 'Twilight Kobold'), ('mosquito_swarm', 'Mosquito Swarm'), ('death_tome', 'Death Tome'), ('minotaur', 'Minotaur'), ('fire_beetle', 'Fire Beetle'), ('slime_beetle', 'Slime Beetle'), ('pinch_beetle', 'Pinch Beetle'), ('maze_slime', 'Maze Slime'), ('redcap_sapper', 'Redcap Sapper'), ('mist_wolf', 'Mist Wolf'), ('king_spider', 'King Spider'), ('mini_ghast', 'Mini Ghast'), ('tower_ghast', 'Tower Ghast'), ('tower_golem', 'Tower Golem'), ('tower_termite', 'Tower Termite'), ('tower_broodling', 'Redscale Broodling'), ('block_goblin', 'Block&Chain Goblin'), ('helmet_crab', 'Helmet Crab')]},
            'Mob:ProjectZulu|Core.Mimic#hovering': 'projectzulu:mimic', 'Mob:ProjectZulu|Core.Haunted Armor#hovering': 'projectzulu:haunted_armor'}
WOOL = ['white', 'orange', 'magenta', 'light_blue', 'yellow', 'lime', 'pink', 'gray', 'light_gray', 'cyan', 'purple', 'blue',
        'brown', 'green', 'red', 'black']
SIDE = {2: 'north', 3: 'south', 4: 'west', 5: 'east'}
STAIRS = {53: 'oak', 67: 'cobblestone', 108: 'brick', 109: 'stone_brick', 114: 'nether_brick', 128: 'sandstone', 134: 'spruce',
          135: 'birch', 136: 'jungle', 156: 'quartz'}
SLABS = ['smooth_stone', 'sandstone', 'petrified_oak', 'cobblestone', 'brick', 'stone_brick', 'nether_brick', 'quartz']
RAILS = ['north_south', 'east_west', 'ascending_east', 'ascending_west', 'ascending_north', 'ascending_south', 'south_east',
         'south_west', 'north_west', 'north_east']
POTS = ['flower_pot', 'potted_poppy', 'potted_dandelion', 'potted_oak_sapling', 'potted_spruce_sapling', 'potted_birch_sapling',
        'potted_jungle_sapling', 'potted_red_mushroom', 'potted_brown_mushroom', 'potted_cactus', 'potted_dead_bush', 'potted_fern']


def flag(value):
    return 'true' if value else 'false'


# ExtrabiomesXL (ids of the pack configuration): sub-blocks by metadata
EBXL = {902: ['brown_autumn_leaves', 'orange_autumn_leaves', 'purple_autumn_leaves', 'yellow_autumn_leaves'],
        910: ['fir_leaves', 'redwood_leaves', 'acacia_leaves'],
        908: ['autumn_shrub', 'hydrangea', 'buttercups', 'purple_flower', 'tiny_cactus', 'root', 'toadstool', 'calla_lilies'],
        909: ['brown_grass', 'short_brown_grass', 'dead_grass', 'tall_dead_grass', 'dead_yellow_grass'],
        912: ['redwood_planks', 'fir_planks', 'acacia_planks'],
        922: ['brown_autumn_sapling', 'orange_autumn_sapling', 'purple_autumn_sapling', 'yellow_autumn_sapling', 'fir_sapling',
              'redwood_sapling', 'acacia_sapling']}
EBXL_SIMPLE = {903: 'cattail', 911: 'leaf_pile', 917: 'quicksand'}
QUARTER = {913: 'nw', 914: 'ne', 915: 'sw', 916: 'se'}
AXIS = {0: 'y', 4: 'x', 8: 'z', 12: 'y'}


def ebxl(bid, meta):
    if bid in (902, 910):
        return f'extrabiomesxl:{EBXL[bid][meta & 3]}[persistent=false]'
    if bid in EBXL:
        return 'extrabiomesxl:' + EBXL[bid][meta & 7 if bid == 922 else meta]
    if bid in EBXL_SIMPLE:
        return 'extrabiomesxl:' + EBXL_SIMPLE[bid]
    if bid == 904:
        return f'extrabiomesxl:{["fir", "acacia"][meta & 3]}_log[axis={AXIS[meta & 12]}]'
    if bid in QUARTER:
        return f'extrabiomesxl:{["redwood", "fir", "oak"][meta & 3]}_quarter_log[axis={AXIS[meta & 12]},bark={QUARTER[bid]}]'
    return None


# Natura (ids of the pack configuration)
NATURA_LOGS = {1259: ['eucalyptus', 'sakura', 'ghostwood', 'hopseed'], 1248: ['maple', 'silverbell', 'amaranth', 'tiger'],
               1258: ['willow'], 1235: ['darkwood', 'fusewood']}
NATURA_LEAVES = {1238: ['redwood', 'eucalyptus', 'hopseed', 'redwood'], 1255: ['sakura', 'ghostwood', 'bloodwood', 'willow'],
                 1247: ['maple', 'silverbell', 'amaranth', 'tiger'],
                 1234: ['darkwood', 'flowering_darkwood', 'fruit_darkwood', 'fusewood']}
NATURA_SAPLINGS = {1256: ['redwood', 'eucalyptus', 'hopseed', 'sakura', 'ghostwood', 'bloodwood', 'darkwood', 'fusewood'],
                   1249: ['maple', 'silverbell', 'amaranth', 'tiger', 'willow']}
NATURA_BUSHES = {1226: ['raspberry', 'blueberry', 'blackberry', 'maloberry'], 1244: ['blightberry', 'duskberry', 'skyberry', 'stingberry']}
NATURA_GLOWSHROOMS = {1229: 'blue', 1242: 'green', 1246: 'purple'}
NATURA_WOODS = ['eucalyptus', 'sakura', 'ghostwood', 'redwood', 'bloodwood', 'hopseed', 'maple', 'silverbell', 'amaranth', 'tiger', 'willow',
                'darkwood', 'fusewood']
NATURA_SIMPLE = {1239: 'bluebells', 252: 'heat_sand', 253: 'tainted_soil'}


def pick(names, i):
    return names[i] if i < len(names) else names[0]


def natura(bid, meta):
    """Natura blocks; the arms of the saguaro trunk (1253:0) are checked against the world in main()."""
    if bid in NATURA_LOGS:
        return f'natura:{pick(NATURA_LOGS[bid], meta & 3)}_log[axis={AXIS[meta & 12]}]'
    if bid == 1251:
        return 'natura:' + pick(['redwood_bark', 'redwood_heart', 'redwood_root'], meta)
    if bid == 1227:
        if meta >= 12:
            return 'natura:bloodwood_bark'
        return f'natura:bloodwood_log[axis={AXIS[meta & 12]},bark={["nw", "ne", "sw", "se"][meta & 3]}]'
    if bid in NATURA_LEAVES:
        return f'natura:{NATURA_LEAVES[bid][meta & 3]}_leaves[persistent=false]'
    if bid in NATURA_SAPLINGS:
        return f'natura:{pick(NATURA_SAPLINGS[bid], meta & 7)}_sapling[stage={1 if meta & 8 else 0}]'
    if bid in NATURA_BUSHES:
        return f'natura:{NATURA_BUSHES[bid][meta & 3]}_bush[age={(meta >> 2) & 3}]'
    if bid == 1231:
        return f'natura:{["white", "dark", "ash", "sulfur"][meta & 3]}_cloud'
    if bid == 1233:
        return f'natura:barley_crop[age={meta}]' if meta <= 3 else f'natura:cotton_crop[age={min(meta - 4, 4)}]'
    if bid in NATURA_SIMPLE:
        return 'natura:' + NATURA_SIMPLE[bid]
    if bid == 1253:
        if meta in (1, 2):
            return f'natura:saguaro_sprout[age={meta - 1}]'
        if 3 <= meta <= 6:
            return f'natura:saguaro_fruit[facing={ {3: "east", 4: "south", 5: "west", 6: "north"}[meta] }]'
        return 'natura:saguaro'
    if bid == 1257:
        return (f'natura:thornvines[south={flag(meta & 1)},west={flag(meta & 2)},north={flag(meta & 4)},'
                f'east={flag(meta & 8)}]')
    if bid == 1241:
        return f'natura:{pick(["green", "purple", "blue"], meta)}_glowshroom'
    if bid in NATURA_GLOWSHROOMS:
        color = NATURA_GLOWSHROOMS[bid]
        if meta in (10, 15):
            return f'natura:{color}_glowshroom_stem[up={flag(meta == 15)},down={flag(meta == 15)},north=true,south=true,east=true,west=true]'
        a = meta == 14
        return (f'natura:{color}_glowshroom_block[up={flag(a or 1 <= meta <= 9)},down={flag(a)},north={flag(a or 1 <= meta <= 3)},'
                f'south={flag(a or 7 <= meta <= 9)},west={flag(a or meta in (1, 4, 7))},east={flag(a or meta in (3, 6, 9))}]')
    if bid == 1245:
        return f'natura:{pick(NATURA_WOODS, meta)}_planks'
    return None


TF_LOGS = {1358: ['twilight_oak', 'canopy', 'mangrove', 'darkwood'], 1360: ['time', 'transformation', 'mining', 'sorting']}
TF_LEAVES = {1357: ['twilight_oak', 'canopy', 'mangrove', 'rainbow_oak'], 1359: ['time', 'transformation', 'mining', 'sorting']}
TF_PLANTS = {3: 'moss_patch', 4: 'mayapple', 5: 'clover_patch', 8: 'fiddlehead', 9: 'mushgloom', 13: 'torchberry_plant',
             14: 'root_strand'}
TF_CRITTERS = {1352: 'cicada', 1353: 'firefly', 1363: 'moonworm'}
TF_CRITTER_FACING = {1: 'east', 2: 'west', 3: 'south', 4: 'north', 5: 'up', 6: 'down'}


def twilight(bid, meta):
    """Twilight Forest blocks (Teil 24b)."""
    if bid in TF_LOGS:
        kind = TF_LOGS[bid][meta & 3]
        if meta & 12 == 12:
            return f'twilightforest:{kind}_wood'
        return f'twilightforest:{kind}_log[axis={AXIS[meta & 12]}]'
    if bid in TF_LEAVES:
        return f'twilightforest:{TF_LEAVES[bid][meta & 3]}_leaves[persistent=false]'
    if bid == 1361:
        core = ['time_clock', 'transformation_heart', 'mining_core', 'sorting_engine'][meta & 3]
        return f'twilightforest:{core}[active={flag(meta & 12 != 12)}]'
    if bid == 1365:
        return 'twilightforest:' + TF_PLANTS[meta] if meta in TF_PLANTS else 'minecraft:air'
    if bid == 1367:
        return 'twilightforest:' + ('liveroot_block' if meta == 1 else 'root')
    if bid in TF_CRITTERS:
        return f'twilightforest:{TF_CRITTERS[bid]}[facing={TF_CRITTER_FACING.get(meta & 7, "up")}]'
    if bid == 1354:
        if meta == 0:
            return 'twilightforest:smoker'
        if meta in (1, 2):
            return f'twilightforest:encased_smoker[active={flag(meta == 2)}]'
        if 11 <= meta <= 13:
            return f'twilightforest:encased_fire_jet[state={["idle", "popping", "flame"][meta - 11]}]'
        return f'twilightforest:fire_jet[state={ {9: "popping", 10: "flame"}.get(meta, "idle") }]'
    if bid == 1362:
        return 'twilightforest:' + ['maze_stone', 'maze_stone_brick', 'maze_stone_pillar', 'maze_stone_decorative', 'maze_stone_cracked',
                                    'maze_stone_mossy', 'maze_stone_mosaic', 'maze_stone_border'][meta & 7]
    if bid == 1364:
        return f'twilightforest:nagastone_{"head" if meta < 4 else "body"}[meta={meta}]'
    if bid == 1372:
        return 'twilightforest:' + ['tower_wood', 'encased_tower_wood', 'tower_wood_cracked', 'tower_wood_mossy', 'tower_wood_infested'][meta if meta < 5 else 0]
    if bid == 1351:  # boss spawners (placeholders until Teil 24f)
        return 'twilightforest:' + ['naga', 'lich', 'hydra', 'tower'][meta if meta < 4 else 0] + '_boss_spawner'
    if bid == 1370:  # tower devices (Teil 24e), one block per metadata
        names = ['reappearing_block', 'reappearing_block_active', 'vanishing_block', 'vanishing_block_active', 'locked_vanishing_block',
                 'unlocked_vanishing_block', 'carminite_builder', 'carminite_builder_active', 'carminite_builder_timeout', 'antibuilder',
                 'ghast_trap', 'ghast_trap_active', 'carminite_reactor', 'carminite_reactor_active']
        return 'twilightforest:' + pick(names, meta)
    if bid == 1371:
        names = ['reappearing_trace', 'reappearing_trace_active', 'built_block', 'built_block_active', 'antibuilt_block', 'reactor_debris',
                 'fake_gold', 'fake_diamond']
        return 'twilightforest:' + pick(names, meta)
    if bid == 1368:
        names = ['twilight_oak', 'canopy', 'mangrove', 'darkwood', 'hollow_oak', 'time', 'transformation', 'mining', 'sorting',
                 'rainbow_oak']
        return f'twilightforest:{pick(names, meta)}_sapling'
    return None


TC_ORES = ['nether_slag', 'cobalt_ore', 'ardite_ore', 'copper_ore', 'tin_ore', 'aluminum_ore', 'stone_slag']
TC_SOILS = ['slimy_mud', 'grout', 'blue_slimy_mud', 'graveyard_soil', 'consecrated_soil', 'blue_slime_dirt']
TC_SEARED = ['seared_bricks', 'seared_stone', 'seared_cobblestone', 'seared_paver', 'cracked_seared_bricks', 'seared_road',
             'fancy_seared_bricks', 'square_seared_bricks', 'chiseled_seared_bricks']


def tconstruct(bid, meta):
    """Tinkers' Construct (Teil 25c/25d): ores, ore berry bushes, slime islands, the blocks of the village pieces."""
    if bid in (1317, 1318):
        kinds = ['iron', 'gold', 'copper', 'tin'] if bid == 1317 else ['aluminum', 'essence']
        return f'tconstruct:{pick(kinds, meta & 3)}_oreberry_bush[age={meta >> 2 & 3}]'
    if bid == 1319:
        return f'tconstruct:{pick(["iron", "gold", "copper", "tin", "aluminum", "cobalt"], meta)}_gravel_ore'
    if bid == 1320:
        return 'tconstruct:' + pick(TC_ORES, meta)
    if bid == 1323:
        return 'tconstruct:' + pick(TC_SOILS, meta)
    if bid == 1345:
        return f'tconstruct:congealed_{pick(["blue", "green", "purple"], meta)}_slime'
    if bid == 1350:
        return f'tconstruct:liquid_blue_slime[level={meta}]'
    if bid == 2384:
        return 'tconstruct:slime_grass_dirt' if meta & 1 else 'tconstruct:slime_grass'
    if bid == 2385:
        return 'tconstruct:slime_leaves[persistent=false]'
    if bid == 2386:
        return 'tconstruct:slime_tall_grass'
    if bid == 2387:
        return f'tconstruct:slime_sapling[stage={1 if meta & 8 else 0}]'
    if bid == 1326:
        if meta == 0:
            return 'tconstruct:tool_station'
        if meta <= 4:
            return f'tconstruct:{pick(["oak", "spruce", "birch", "jungle"], meta - 1)}_part_builder'
        if meta <= 9:
            return 'tconstruct:pattern_chest'
        return f'tconstruct:{pick(["oak", "spruce", "birch", "jungle"], meta - 10)}_stencil_table'
    if bid == 1322:
        return 'tconstruct:' + ({0: 'smeltery_controller', 1: 'smeltery_drain'}.get(meta) or TC_SEARED[max(0, min(meta - 3, 8))])
    if bid == 1321:
        return 'tconstruct:' + {1: 'seared_faucet', 2: 'casting_basin'}.get(meta, 'casting_table')
    return None


def mod_meta(bid, meta):
    """Blocks of mods whose metadata matters."""
    tc = tconstruct(bid, meta)
    if tc:
        return tc
    if bid == 1356:  # Twilight Forest hedge: metadata 1 is the darkwood leaves of the dark forest canopy
        return 'twilightforest:darkwood_leaves' if meta == 1 else 'twilightforest:hedge'
    if bid == 1366:  # Twilight Forest portal
        return 'twilightforest:twilight_portal'
    tf = twilight(bid, meta)
    if tf:
        return tf
    if bid == 1290:  # offLawn sunflower: 0 lower, 1 upper half
        return f'offlawn:sunflower[half={"upper" if meta == 1 else "lower"}]'
    if bid == 144:  # skulls: 1 on the floor (kind and rotation in "K" lines), 2 to 5 on a wall
        return 'minecraft:skeleton_skull' if not 2 <= meta <= 5 else f'minecraft:skeleton_wall_skull[facing={SIDE[meta]}]'
    if bid in WILDCAVES:
        names = WILDCAVES[bid]
        return 'wildcaves3:' + names[min(meta, len(names) - 1)]
    # Project Zulu
    if bid == 951:
        return f'projectzulu:aloe_vera[age={min(meta, 8)}]'
    if bid == 958:
        return f'projectzulu:night_bloom[stage={min(meta, 4)}]'
    if bid == 959:
        return 'projectzulu:palm_slab[type=double]'
    if bid == 964:
        return f'projectzulu:palm_slab[type={"top" if meta & 8 else "bottom"}]'
    if bid == 968:
        return f'projectzulu:tombstone[rotation={meta & 7}]'
    return None


def block(bid, meta):
    """Block (with the states that matter) a 1.5.2 id and metadata must have become."""
    if bid in MODS:
        return MODS[bid]
    mod = mod_meta(bid, meta)
    if mod:
        return mod
    if bid >= 256:
        mod = ebxl(bid, meta)
        if mod:
            return mod
    mod = natura(bid, meta)
    if mod:
        return mod
    if bid == 1003:  # Artifice flora: lotus (3 open, 4 closed)
        return 'artifice:' + {0: 'bluebell', 1: 'orchid', 2: 'iris'}.get(meta, f'lotus[open={"false" if meta == 4 else "true"}]')
    if bid == 1014:  # Artifice lotus lily
        return f'artifice:lotus_lily[open={"false" if meta == 1 else "true"}]'
    if bid in (10, 11) and meta:
        return f'minecraft:lava[level={meta}]'
    if bid in SIMPLE:
        return 'minecraft:' + SIMPLE[bid]
    if bid == 17:
        kind = WOOD[meta & 3]
        if meta & 12 == 12:
            return f'minecraft:{kind}_wood'
        return f'minecraft:{kind}_log[axis={ {0: "y", 4: "x", 8: "z"}[meta & 12] }]'
    if bid == 18:
        return f'minecraft:{WOOD[meta & 3]}_leaves[persistent=false]'
    if bid == 31:
        return 'minecraft:' + {1: 'short_grass', 2: 'fern'}.get(meta, 'dead_bush')
    if bid == 44:
        return f'minecraft:{SLABS[meta & 7]}_slab[type={"top" if meta & 8 else "bottom"}]'
    if bid == 43:
        if meta in (8, 9, 15):
            return 'minecraft:' + {8: 'smooth_stone', 9: 'smooth_sandstone', 15: 'smooth_quartz'}[meta]
        return f'minecraft:{SLABS[meta & 7]}_slab[type=double]'
    if bid == 125:
        return f'minecraft:{WOOD[meta & 7] if meta & 7 < 4 else "oak"}_slab[type=double]'
    if bid == 6:
        return f'minecraft:{WOOD[meta & 3]}_sapling[stage={1 if meta & 8 else 0}]'
    if bid == 24:
        return 'minecraft:' + {1: 'chiseled_sandstone', 2: 'cut_sandstone'}.get(meta, 'sandstone')
    if bid == 26:
        return (f'minecraft:red_bed[facing={FACING[meta & 3]},part={"head" if meta & 8 else "foot"},'
                f'occupied={flag(meta & 4)}]')
    if bid in (27, 28, 157):
        name = {27: 'powered_rail', 28: 'detector_rail', 157: 'activator_rail'}[bid]
        return f'minecraft:{name}[shape={RAILS[meta & 7] if meta & 7 < 6 else "north_south"}]'
    if bid == 34:
        return f'minecraft:piston_head[facing={ {0: "down", 1: "up", **SIDE}.get(meta & 7, "east") },type={"sticky" if meta & 8 else "normal"}]'
    if bid == 62:
        return f'minecraft:furnace[facing={SIDE.get(meta, "north")},lit=true]'
    if bid == 63:
        return f'minecraft:oak_sign[rotation={meta}]'
    if bid == 68:
        return f'minecraft:oak_wall_sign[facing={SIDE.get(meta, "north")}]'
    if bid in (75, 76):
        return ('minecraft:redstone_torch' if meta not in (1, 2, 3, 4)
                else f'minecraft:redstone_wall_torch[facing={ {1: "east", 2: "west", 3: "south", 4: "north"}[meta] }]')
    if bid == 84:
        return f'minecraft:jukebox[has_record={flag(meta)}]'
    if bid == 91:
        return f'minecraft:jack_o_lantern[facing={FACING[meta & 3]}]'
    if bid == 92:
        return f'minecraft:cake[bites={min(meta, 6)}]'
    if bid == 94:
        return f'minecraft:repeater[facing={FACING[meta & 3]},delay={(meta >> 2) + 1}]'
    if bid == 96:
        return (f'minecraft:oak_trapdoor[facing={["north", "south", "west", "east"][meta & 3]},'
                f'half={"top" if meta & 8 else "bottom"},open={flag(meta & 4)}]')
    if bid in (104, 105):
        return f'minecraft:{"pumpkin" if bid == 104 else "melon"}_stem[age={meta & 7}]'
    if bid == 107:
        return f'minecraft:oak_fence_gate[facing={FACING[meta & 3]},open={flag(meta & 4)}]'
    if bid == 117:
        return (f'minecraft:brewing_stand[has_bottle_0={flag(meta & 1)},has_bottle_1={flag(meta & 2)},'
                f'has_bottle_2={flag(meta & 4)}]')
    if bid in (130, 146):
        if bid == 146:
            return 'minecraft:trapped_chest'  # pairs like chests
        return f'minecraft:ender_chest[facing={SIDE.get(meta, "north")}]'
    if bid == 139:
        return 'minecraft:mossy_cobblestone_wall' if meta == 1 else 'minecraft:cobblestone_wall'
    if bid == 143:
        return f'minecraft:oak_button[face=wall,facing={ {1: "east", 2: "west", 3: "south", 4: "north"}.get(meta & 7, "north") }]'
    if bid == 145:
        return f'minecraft:{["anvil", "chipped_anvil", "damaged_anvil"][min(meta >> 2, 2)]}[facing={FACING[meta & 3]}]'
    if bid in (149, 150):
        return f'minecraft:comparator[facing={FACING[meta & 3]},mode={"subtract" if meta & 4 else "compare"}]'
    if bid == 154:
        return f'minecraft:hopper[facing={ {0: "down", **SIDE}.get(meta & 7, "down") }]'
    if bid == 155:
        return 'minecraft:' + {1: 'chiseled_quartz_block', 2: 'quartz_pillar[axis=y]', 3: 'quartz_pillar[axis=x]',
                               4: 'quartz_pillar[axis=z]'}.get(meta, 'quartz_block')
    if bid == 126:
        return f'minecraft:{WOOD[meta & 3]}_slab[type={"top" if meta & 8 else "bottom"}]'
    if bid == 5:
        return f'minecraft:{WOOD[meta & 3]}_planks'
    if bid == 35:
        return f'minecraft:{WOOL[meta]}_wool'
    if bid in (23, 29, 33, 158):
        name = {23: 'dispenser', 29: 'sticky_piston', 33: 'piston', 158: 'dropper'}[bid]
        return f'minecraft:{name}[facing={ {0: "down", 1: "up", **SIDE}.get(meta & 7, "east") }]'
    if bid == 50:
        return 'minecraft:torch' if meta not in (1, 2, 3, 4) else f'minecraft:wall_torch[facing={ {1: "east", 2: "west", 3: "south", 4: "north"}[meta] }]'
    if bid in STAIRS:
        return (f'minecraft:{STAIRS[bid]}_stairs[facing={["east", "west", "south", "north"][meta & 3]},'
                f'half={"top" if meta & 4 else "bottom"}]')
    if bid == 55:
        return f'minecraft:redstone_wire[power={meta}]'
    if bid in (59, 141, 142):
        return f'minecraft:{ {59: "wheat", 141: "carrots", 142: "potatoes"}[bid] }[age={meta & 7}]'
    if bid == 60:
        return 'minecraft:farmland'
    if bid in (61, 65):
        return f'minecraft:{"furnace" if bid == 61 else "ladder"}[facing={SIDE.get(meta, "north")}]'
    if bid in (64, 71, 1115):
        # facing and hinge are completed from the other half by the port; the half itself is what the metadata says
        # (1115: the transient door of the Dimensional Doors rift gateways)
        name = {64: 'minecraft:oak_door', 71: 'minecraft:iron_door', 1115: 'dimdoors:transient_door'}[bid]
        if meta & 8:
            return f'{name}[half=upper,hinge={"right" if meta & 1 else "left"}]'
        return f'{name}[half=lower,facing={["east", "south", "west", "north"][meta & 3]},open={flag(meta & 4)}]'
    if bid == 66:
        return f'minecraft:rail[shape={RAILS[meta if meta < 10 else 0]}]'
    if bid == 69:
        face, facing = {1: ('wall', 'east'), 2: ('wall', 'west'), 3: ('wall', 'south'), 4: ('wall', 'north'), 5: ('floor', 'north'),
                        6: ('floor', 'east'), 7: ('ceiling', 'north'), 0: ('ceiling', 'east')}[meta & 7]
        return f'minecraft:lever[face={face},facing={facing},powered={flag(meta & 8)}]'
    if bid == 77:
        return f'minecraft:stone_button[face=wall,facing={ {1: "east", 2: "west", 3: "south", 4: "north"}.get(meta & 7, "north") }]'
    if bid == 93:
        return f'minecraft:repeater[facing={FACING[meta & 3]},delay={(meta >> 2) + 1}]'
    if bid == 97:
        return 'minecraft:' + {1: 'infested_cobblestone', 2: 'infested_stone_bricks'}.get(meta, 'infested_stone')
    if bid == 98:
        return 'minecraft:' + ['stone_bricks', 'mossy_stone_bricks', 'cracked_stone_bricks', 'chiseled_stone_bricks'][meta & 3]
    if bid == 118:
        return 'minecraft:cauldron' if meta & 3 == 0 else f'minecraft:water_cauldron[level={meta & 3}]'
    if bid == 120:
        return f'minecraft:end_portal_frame[facing={FACING[meta & 3]},eye={flag(meta & 4)}]'
    if bid == 131:
        return f'minecraft:tripwire_hook[facing={FACING[meta & 3]},attached={flag(meta & 4)}]'
    if bid == 132:
        return f'minecraft:tripwire[attached={flag(meta & 4)}]'
    if bid == 140:
        return 'minecraft:' + POTS[meta if meta < 12 else 0]
    if bid == 54:
        # two chests side by side form a double chest: facing and halves follow the pair (OldLiveGen.chest)
        return 'minecraft:chest'
    if bid == 78:
        return f'minecraft:snow[layers={(meta & 7) + 1}]'
    if bid == 86:
        return f'minecraft:carved_pumpkin[facing={FACING[meta & 3]}]'
    if bid in (99, 100):
        if meta == 10:
            return 'minecraft:mushroom_stem[up=false,down=false,north=true,south=true,east=true,west=true]'
        if meta == 15:  # stem on all six sides (Twilight Forest's canopy mushrooms)
            return 'minecraft:mushroom_stem[up=true,down=true,north=true,south=true,east=true,west=true]'
        cap = 'brown' if bid == 99 else 'red'
        if meta == 14:  # cap on all six sides (Twilight Forest's mushroom rooms)
            return f'minecraft:{cap}_mushroom_block[up=true,down=true,north=true,south=true,west=true,east=true]'
        top = 1 <= meta <= 9
        return (f'minecraft:{cap}_mushroom_block[up={flag(top)},down=false,north={flag(1 <= meta <= 3)},'
                f'south={flag(7 <= meta <= 9)},west={flag(meta in (1, 4, 7))},east={flag(meta in (3, 6, 9))}]')
    if bid == 106:
        return (f'minecraft:vine[south={flag(meta & 1)},west={flag(meta & 2)},north={flag(meta & 4)},east={flag(meta & 8)}]')
    if bid == 115:
        return f'minecraft:nether_wart[age={min(meta, 3)}]'
    if bid == 127:
        return f'minecraft:cocoa[facing={FACING[meta & 3]},age={min(meta >> 2, 2)}]'
    raise SystemExit(f'verify_blocks.py does not know block {bid}:{meta}')


def main():
    lines = [l.split() for l in open(sys.argv[1]) if l.strip()]
    dimension = 'minecraft:overworld'
    if lines and lines[0][0] == 'D':
        dimension = lines[0][1]
        lines = lines[1:]
    chunks = sorted({(int(l[0]) >> 4, int(l[2]) >> 4) for l in lines if l[0][0] not in 'BSCEK'})
    with socket.create_connection(('127.0.0.1', int(os.environ.get('RCON_PORT', 25575))), timeout=300) as s:
        if packet(s, 1, 3, 'hexxit')[0] == -1:
            raise SystemExit('rcon: wrong password')

        def test(condition):
            return 'passed' in packet(s, 3, 2, f'execute in {dimension} if ' + condition)[1]

        # nothing may grow, spread or melt between generation and the comparison
        packet(s, 2, 2, 'gamerule minecraft:random_tick_speed 0')
        # ... and nothing may flow, fall or walk through a door while the chunks wait for their turn
        packet(s, 2, 2, 'tick freeze')
        # one chunk after the other: many far apart chunks at once make the generator recompute its tiles over and over
        for cx, cz in chunks:
            packet(s, 2, 2, f'execute in {dimension} run forceload add {cx * 16} {cz * 16}')
            while not test(f'loaded {cx * 16} 64 {cz * 16}'):
                time.sleep(0.2)
        ok = bad = flowed = loose = bok = bbad = tok = tbad = shown = 0


        def unsupported_vine(x, y, z, meta):
            """A vine (Wild Caves 3 hangs them in the air) none of whose sides has a block behind it."""
            for bit, (dx, dz) in ((1, (0, 1)), (2, (-1, 0)), (4, (0, -1)), (8, (1, 0))):
                if meta & bit and not test(f'block {x + dx} {y} {z + dz} #minecraft:air') \
                        and not test(f'block {x + dx} {y} {z + dz} minecraft:vine') \
                        and not test(f'block {x + dx} {y} {z + dz} #minecraft:rails') \
                        and not test(f'block {x + dx} {y} {z + dz} minecraft:water'):
                    return False
            return True

        def saguaro(x, y, z):
            """SaguaroBlock.connect: up to a trunk above, down unless air below, arms to trunks next to it when
            this block or the neighbour has air below."""
            def trunk(x, y, z):
                return test(f'block {x} {y} {z} natura:saguaro')

            def air(x, y, z):
                return test(f'block {x} {y} {z} #minecraft:air')
            air_below = air(x, y - 1, z)
            arms = []
            for name, dx, dz in (('north', 0, -1), ('east', 1, 0), ('south', 0, 1), ('west', -1, 0)):
                arms.append(f'{name}={flag(trunk(x + dx, y, z + dz) and (air_below or air(x + dx, y - 1, z + dz)))}')
            return f'natura:saguaro[up={flag(trunk(x, y + 1, z))},down={flag(not air_below)},{",".join(arms)}]'

        def report(*what):
            nonlocal shown
            if shown < int(os.environ.get("VERIFY_SHOW", 20)):
                shown += 1
                print(*what)

        for l in sorted(lines, key=lambda l: l[0] == 'E'):
            if l[0] == 'B':
                if test(f'biome {l[1]} 70 {l[2]} {l[3]}'):
                    bok += 1
                else:
                    bbad += 1
                    report('BIOME MISMATCH', ' '.join(l))
            elif l[0] == 'S':
                if test(f'block {l[1]} {l[2]} {l[3]} minecraft:spawner{{SpawnData:{{entity:{{id:"{MOBS[" ".join(l[4:])]}"}}}}}}'):
                    tok += 1
                else:
                    tbad += 1
                    report('SPAWNER MISMATCH', ' '.join(l))
            elif l[0] == 'E':
                # entities may have walked or rolled a little since they were generated
                x, y, z = (float(v) for v in l[1:4])
                selector = f'entity @e[type={ENTITIES[" ".join(l[4:])]},x={x},y={y},z={z},distance=..48]'
                # entities of a freshly generated chunk appear a moment after its blocks
                if test(selector) or any(time.sleep(1) or test(selector) for _ in range(10)):
                    tok += 1
                else:
                    tbad += 1
                    report('ENTITY MISMATCH', ' '.join(l))
            elif l[0] == 'K':
                if test(f'block {l[1]} {l[2]} {l[3]} minecraft:{SKULLS[int(l[4])]}[rotation={l[5]}]'):
                    tok += 1
                else:
                    tbad += 1
                    report('SKULL MISMATCH', ' '.join(l))
            elif l[0] == 'C':
                n = int(l[4])
                least = int(l[5]) if len(l) > 5 else n
                pos = f'{l[1]} {l[2]} {l[3]}'
                if (least == 0 or test(f'data block {pos} Items[{least - 1}]')) and not test(f'data block {pos} Items[{n}]'):
                    tok += 1
                else:
                    tbad += 1
                    report('CHEST MISMATCH', ' '.join(l))
            else:
                x, y, z, bid = map(int, l[:4])
                meta = int(l[4]) if len(l) > 4 else 0
                want = block(bid, meta)
                if bid == 1253 and meta in (0, 7, 8, 9, 10, 11, 12, 13, 14, 15):
                    want = saguaro(x, y, z)
                if test(f'block {x} {y} {z} {want}'):
                    ok += 1
                elif bid not in (8, 9, 10, 11) and (
                        test(f'block {x} {y} {z} minecraft:water') and not test(f'block {x} {y} {z} minecraft:water[level=0]')
                        or test(f'block {x} {y} {z} minecraft:lava') and not test(f'block {x} {y} {z} minecraft:lava[level=0]')):
                    flowed += 1
                elif bid == 106 and (test(f'block {x} {y} {z} #minecraft:air') or test(f'block {x} {y} {z} minecraft:vine[up=true]')) \
                        and unsupported_vine(x, y, z, meta):
                    # a vine without hold on its side: the first neighbour update removes it, or leaves only the part
                    # under the ceiling (1.5.2 did the same once a neighbour changed)
                    loose += 1
                elif bid in (10, 11) and any(test(f'block {x} {y} {z} minecraft:{b}') for b in ('obsidian', 'cobblestone', 'stone')):
                    flowed += 1   # lava that flowing water has reached
                else:
                    bad += 1
                    report('BLOCK MISMATCH', x, y, z, f'{bid}:{meta}', want)
        for cx, cz in chunks:
            packet(s, 2, 2, f'execute in {dimension} run forceload remove {cx * 16} {cz * 16}')
        packet(s, 2, 2, 'tick unfreeze')
    print(f'blocks: {ok} match, {bad} differ, {flowed} reached by flowing liquid, {loose} vines without hold gone; biomes: {bok} match, {bbad} differ; '
          f'spawners/chests/entities: {tok} match, {tbad} differ; {len(chunks)} chunks')
    sys.exit(1 if bad or bbad or tbad else 0)


if __name__ == '__main__':
    main()
