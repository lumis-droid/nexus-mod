package com.nexus;

import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.npc.Villager;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.common.extensions.IForgeMenuType;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

@Mod(NexusMod.MODID)
public class NexusMod {
    public static final String MODID = "nexus";

    public static final DeferredRegister<Item> ITEMS = DeferredRegister.create(ForgeRegistries.ITEMS, MODID);
    public static final DeferredRegister<Block> BLOCKS = DeferredRegister.create(ForgeRegistries.BLOCKS, MODID);
    public static final DeferredRegister<CreativeModeTab> TABS = DeferredRegister.create(Registries.CREATIVE_MODE_TAB, MODID);
    public static final DeferredRegister<BlockEntityType<?>> BLOCK_ENTITIES = DeferredRegister.create(ForgeRegistries.BLOCK_ENTITY_TYPES, MODID);
    public static final DeferredRegister<MenuType<?>> MENUS = DeferredRegister.create(ForgeRegistries.MENU_TYPES, MODID);
    public static final DeferredRegister<EntityType<?>> ENTITIES = DeferredRegister.create(ForgeRegistries.ENTITY_TYPES, MODID);
    public static final DeferredRegister<net.minecraft.world.effect.MobEffect> EFFECTS = DeferredRegister.create(ForgeRegistries.MOB_EFFECTS, MODID);
    public static final DeferredRegister<net.minecraft.sounds.SoundEvent> SOUNDS = DeferredRegister.create(ForgeRegistries.SOUND_EVENTS, MODID);

    public static final RegistryObject<net.minecraft.world.effect.MobEffect> CORRUPTION_EFFECT = EFFECTS.register("corruption", CorruptionEffect::new);
    public static final RegistryObject<net.minecraft.sounds.SoundEvent> MUSIC_KAELEN = SOUNDS.register("music.kaelen_fight",
            () -> net.minecraft.sounds.SoundEvent.createVariableRangeEvent(new net.minecraft.resources.ResourceLocation(MODID, "music.kaelen_fight")));

    public static final RegistryObject<Item> ASTREON = ITEMS.register("astreon",
            () -> new AstreonItem(new Item.Properties().stacksTo(1)));
    public static final RegistryObject<Item> RENFORCEUR = ITEMS.register("renforceur",
            () -> new ReinforcerItem(new Item.Properties().stacksTo(1)));
    public static final RegistryObject<Item> DEMATERIALISATEUR = ITEMS.register("dematerialisateur",
            () -> new DematerializerItem(new Item.Properties().stacksTo(1)));
    public static final RegistryObject<Item> ANNULATEUR = ITEMS.register("annulateur",
            () -> new AnnulateurItem(new Item.Properties().stacksTo(1)));
    public static final RegistryObject<Item> CLE_DONJON = ITEMS.register("cle_donjon",
            () -> new DungeonKeyItem(new Item.Properties().stacksTo(1)));
    public static final RegistryObject<Item> LOOTBOX = ITEMS.register("lootbox",
            () -> new LootboxItem(new Item.Properties().stacksTo(64)));
    public static final RegistryObject<Item> CORDE = ITEMS.register("corde",
            () -> new CordeItem(new Item.Properties().stacksTo(16)));
    public static final RegistryObject<Item> CISEAUX = ITEMS.register("ciseaux",
            () -> new CiseauxItem(new Item.Properties().durability(64)));
    public static final RegistryObject<Item> PIECE = ITEMS.register("piece",
            () -> new PieceItem(new Item.Properties().stacksTo(64)));
    public static final RegistryObject<Item> CENTIME = ITEMS.register("centime",
            () -> new CentimeItem(new Item.Properties().stacksTo(64)));

    public static final RegistryObject<Item> PRISMA = ITEMS.register("prisma",
            () -> new PrismaItem(new Item.Properties().stacksTo(16)));
    public static final RegistryObject<Item> MARQUEUR_LIEU = ITEMS.register("marqueur_lieu",
            () -> new LocationMarkerItem(new Item.Properties().stacksTo(1)));
    public static final RegistryObject<Block> PRISMA_STAND = BLOCKS.register("stand_prisma",
            () -> new PrismaStandBlock(BlockBehaviour.Properties.of().strength(3f, 9f).requiresCorrectToolForDrops().lightLevel(s -> 6)));
    public static final RegistryObject<Item> PRISMA_STAND_ITEM = ITEMS.register("stand_prisma",
            () -> new BlockItem(PRISMA_STAND.get(), new Item.Properties()));
    public static final RegistryObject<BlockEntityType<PrismaStandBlockEntity>> PRISMA_STAND_BE = BLOCK_ENTITIES.register("stand_prisma",
            () -> BlockEntityType.Builder.of(PrismaStandBlockEntity::new, PRISMA_STAND.get()).build(null));

    public static final RegistryObject<Item> ARTEFACT_AURORE = ITEMS.register("artefact_aurore",
            () -> new ArtifactItem(1.0f, 0.84f, 0.31f, "tooltip.nexus.artefact_aurore"));
    public static final RegistryObject<Item> ARTEFACT_ABYSSE = ITEMS.register("artefact_abysse",
            () -> new ArtifactItem(0.59f, 0.27f, 0.86f, "tooltip.nexus.artefact_abysse"));
    public static final RegistryObject<Item> ARTEFACT_GLACIER = ITEMS.register("artefact_glacier",
            () -> new ArtifactItem(0.35f, 0.78f, 0.92f, "tooltip.nexus.artefact_glacier"));
    public static final RegistryObject<Item> ARTEFACT_SYLVE = ITEMS.register("artefact_sylve",
            () -> new ArtifactItem(0.35f, 0.78f, 0.43f, "tooltip.nexus.artefact_sylve"));

    public static final RegistryObject<Block> PILIER_NEXUS = BLOCKS.register("pilier_nexus",
            () -> new PilierNexusBlock(BlockBehaviour.Properties.of().strength(30f, 1200f).requiresCorrectToolForDrops().noOcclusion().lightLevel(s -> 8)));
    public static final RegistryObject<Item> PILIER_NEXUS_ITEM = ITEMS.register("pilier_nexus",
            () -> new BlockItem(PILIER_NEXUS.get(), new Item.Properties()));
    public static final RegistryObject<Block> PILIER_ANCRAGE = BLOCKS.register("pilier_ancrage",
            () -> new PilierAncrageBlock(BlockBehaviour.Properties.of().strength(30f, 1200f).requiresCorrectToolForDrops().noOcclusion().lightLevel(s -> 5)));
    public static final RegistryObject<Item> PILIER_ANCRAGE_ITEM = ITEMS.register("pilier_ancrage",
            () -> new BlockItem(PILIER_ANCRAGE.get(), new Item.Properties()));
    public static final RegistryObject<BlockEntityType<PilierBlockEntity>> PILIER_BE = BLOCK_ENTITIES.register("pilier",
            () -> BlockEntityType.Builder.of(PilierBlockEntity::new, PILIER_NEXUS.get(), PILIER_ANCRAGE.get()).build(null));

    public static final RegistryObject<Block> NYXITE_ORE = BLOCKS.register("nyxite_ore",
            () -> new Block(BlockBehaviour.Properties.of().strength(5f, 9f).requiresCorrectToolForDrops().lightLevel(s -> 7)));
    public static final RegistryObject<Block> ARDENT_ORE = BLOCKS.register("ardent_ore",
            () -> new net.minecraft.world.level.block.DropExperienceBlock(
                    BlockBehaviour.Properties.of().strength(4.5f, 3f).requiresCorrectToolForDrops().lightLevel(s -> 9),
                    net.minecraft.util.valueproviders.UniformInt.of(3, 7)));
    public static final RegistryObject<Item> ARDENT_ORE_ITEM = ITEMS.register("ardent_ore",
            () -> new BlockItem(ARDENT_ORE.get(), new Item.Properties()));
    public static final RegistryObject<Item> ECLAT_ARDENT = ITEMS.register("eclat_ardent",
            () -> new PageItem(new Item.Properties().stacksTo(64).rarity(net.minecraft.world.item.Rarity.UNCOMMON), false,
                    "tooltip.nexus.eclat_ardent", "tooltip.nexus.eclat_ardent2"));

    public static final RegistryObject<Block> RESERVOIR_LAVE = BLOCKS.register("reservoir_lave",
            () -> new FonderieReservoirBlock(BlockBehaviour.Properties.of().strength(3f, 6f)
                    .lightLevel(s -> s.getValue(FonderieReservoirBlock.NIVEAU) > 0 ? 7 : 0)));
    public static final RegistryObject<Item> RESERVOIR_LAVE_ITEM = ITEMS.register("reservoir_lave",
            () -> new BlockItem(RESERVOIR_LAVE.get(), new Item.Properties()));
    public static final RegistryObject<Block> FONDEUR_ARDENT = BLOCKS.register("fondeur_ardent",
            () -> new FonderieFondeurBlock(BlockBehaviour.Properties.of().strength(3f, 6f)
                    .lightLevel(s -> s.getValue(FonderieFondeurBlock.ALLUME) ? 10 : 0)));
    public static final RegistryObject<Item> FONDEUR_ARDENT_ITEM = ITEMS.register("fondeur_ardent",
            () -> new BlockItem(FONDEUR_ARDENT.get(), new Item.Properties()));
    public static final RegistryObject<Block> PORTE_MOTIF = BLOCKS.register("porte_motif",
            () -> new PorteMotifBlock(BlockBehaviour.Properties.of().strength(3f, 6f).noOcclusion()
                    .lightLevel(s -> s.getValue(PorteMotifBlock.ETAPE) == 2 ? 12 : 0)));
    public static final RegistryObject<Item> PORTE_MOTIF_ITEM = ITEMS.register("porte_motif",
            () -> new BlockItem(PORTE_MOTIF.get(), new Item.Properties()));
    public static final RegistryObject<BlockEntityType<FonderieFondeurBlockEntity>> FONDEUR_BE = BLOCK_ENTITIES.register("fondeur_ardent",
            () -> BlockEntityType.Builder.of(FonderieFondeurBlockEntity::new, FONDEUR_ARDENT.get()).build(null));
    public static final RegistryObject<BlockEntityType<PorteMotifBlockEntity>> PORTE_MOTIF_BE = BLOCK_ENTITIES.register("porte_motif",
            () -> BlockEntityType.Builder.of(PorteMotifBlockEntity::new, PORTE_MOTIF.get()).build(null));

    public static final RegistryObject<Item> MOTIF_VIERGE = ITEMS.register("motif_vierge",
            () -> new PageItem(new Item.Properties().stacksTo(16), false,
                    "tooltip.nexus.motif_vierge", "tooltip.nexus.motif_vierge2"));
    public static final RegistryObject<Item> LINGOT_ARDENT = ITEMS.register("lingot_ardent",
            () -> new PageItem(new Item.Properties().stacksTo(64).rarity(net.minecraft.world.item.Rarity.UNCOMMON), false,
                    "tooltip.nexus.lingot_ardent", "tooltip.nexus.lingot_ardent2"));
    public static final RegistryObject<Item> EPEE_ARDENTE = ITEMS.register("epee_ardente", EpeeArdenteItem::new);
    public static final RegistryObject<Item> PIOCHE_ARDENTE = ITEMS.register("pioche_ardente", PiocheArdenteItem::new);
    public static final RegistryObject<Item> LAME_ARDENTE = ITEMS.register("lame_ardente",
            () -> new PageItem(new Item.Properties().stacksTo(16).rarity(net.minecraft.world.item.Rarity.UNCOMMON), false,
                    "tooltip.nexus.lame_ardente", "tooltip.nexus.lame_ardente2"));
    public static final RegistryObject<Item> TETE_PIOCHE_ARDENTE = ITEMS.register("tete_pioche_ardente",
            () -> new PageItem(new Item.Properties().stacksTo(16).rarity(net.minecraft.world.item.Rarity.UNCOMMON), false,
                    "tooltip.nexus.tete_pioche_ardente", "tooltip.nexus.tete_pioche_ardente2"));
    public static final RegistryObject<Item> MOTIF_LINGOT = ITEMS.register("motif_lingot",
            () -> new MotifItem(() -> LINGOT_ARDENT.get(), 2));
    public static final RegistryObject<Item> MOTIF_LAME = ITEMS.register("motif_lame",
            () -> new MotifItem(() -> LAME_ARDENTE.get(), 1));
    public static final RegistryObject<Item> MOTIF_PIOCHE = ITEMS.register("motif_pioche",
            () -> new MotifItem(() -> TETE_PIOCHE_ARDENTE.get(), 1));

    public static final RegistryObject<Item> MOTIF_NYOXITE = ITEMS.register("motif_nyoxite", MotifItem::new);
    public static final RegistryObject<Item> NYOXITE_COLOSSE = ITEMS.register("nyoxite_colosse",
            () -> new NyoxiteArtefactItem(NyoxiteArtefactItem.Pouvoir.COLOSSE));
    public static final RegistryObject<Item> NYOXITE_ZEPHYR = ITEMS.register("nyoxite_zephyr",
            () -> new NyoxiteArtefactItem(NyoxiteArtefactItem.Pouvoir.ZEPHYR));
    public static final RegistryObject<Item> NYOXITE_SALAMANDRE = ITEMS.register("nyoxite_salamandre",
            () -> new NyoxiteArtefactItem(NyoxiteArtefactItem.Pouvoir.SALAMANDRE));
    public static final RegistryObject<Item> NYOXITE_VIE = ITEMS.register("nyoxite_vie",
            () -> new NyoxiteArtefactItem(NyoxiteArtefactItem.Pouvoir.VIE));
    public static final RegistryObject<Item> NYOXITE_SPECTRE = ITEMS.register("nyoxite_spectre",
            () -> new NyoxiteArtefactItem(NyoxiteArtefactItem.Pouvoir.SPECTRE));
    public static final RegistryObject<Item> NYOXITE_ABYSSE = ITEMS.register("nyoxite_abysse",
            () -> new NyoxiteArtefactItem(NyoxiteArtefactItem.Pouvoir.ABYSSE));
    public static final RegistryObject<Item> NYOXITE_TROUBLE = ITEMS.register("nyoxite_trouble",
            () -> new NyoxiteArtefactItem(NyoxiteArtefactItem.Pouvoir.TROUBLE));
    public static final RegistryObject<Item> NYXITE_ORE_ITEM = ITEMS.register("nyxite_ore",
            () -> new BlockItem(NYXITE_ORE.get(), new Item.Properties()));
    public static final RegistryObject<Item> NYXITE = ITEMS.register("nyxite",
            () -> new NyxiteItem(new Item.Properties()));

    public static final RegistryObject<Block> AUTEL = BLOCKS.register("autel_astreon",
            () -> new AutelBlock(BlockBehaviour.Properties.of().strength(50f, 1200f).noOcclusion().lightLevel(s -> 7)));
    public static final RegistryObject<Item> AUTEL_ITEM = ITEMS.register("autel_astreon",
            () -> new BlockItem(AUTEL.get(), new Item.Properties()));

    public static final RegistryObject<Block> DETECTEUR = BLOCKS.register("detecteur",
            () -> new DetectorBlock(BlockBehaviour.Properties.of().strength(-1.0F, 3600000.0F).noLootTable()));
    public static final RegistryObject<Item> DETECTEUR_ITEM = ITEMS.register("detecteur",
            () -> new BlockItem(DETECTEUR.get(), new Item.Properties()));
    public static final RegistryObject<BlockEntityType<DetectorBlockEntity>> DETECTOR_BE = BLOCK_ENTITIES.register("detecteur",
            () -> BlockEntityType.Builder.of(DetectorBlockEntity::new, DETECTEUR.get()).build(null));

    public static final RegistryObject<Block> LOOTBOX_EDITOR = BLOCKS.register("lootbox_editor",
            () -> new LootboxEditorBlock(BlockBehaviour.Properties.of().strength(2f)));
    public static final RegistryObject<Item> LOOTBOX_EDITOR_ITEM = ITEMS.register("lootbox_editor",
            () -> new BlockItem(LOOTBOX_EDITOR.get(), new Item.Properties()));
    public static final RegistryObject<BlockEntityType<LootboxEditorBlockEntity>> LOOTBOX_EDITOR_BE = BLOCK_ENTITIES.register("lootbox_editor",
            () -> BlockEntityType.Builder.of(LootboxEditorBlockEntity::new, LOOTBOX_EDITOR.get()).build(null));
    public static final RegistryObject<MenuType<LootboxMenu>> LOOTBOX_MENU = MENUS.register("lootbox",
            () -> IForgeMenuType.create(LootboxMenu::new));

    public static final RegistryObject<EntityType<MerchantVillager>> MERCHANT = ENTITIES.register("merchant",
            () -> EntityType.Builder.of(MerchantVillager::new, MobCategory.MISC).sized(0.6f, 1.95f).clientTrackingRange(10).build("merchant"));
    public static final RegistryObject<Block> STAND_CORE = BLOCKS.register("stand_core",
            () -> new StandCoreBlock(BlockBehaviour.Properties.of().strength(-1.0F, 3600000.0F).noLootTable()));
    public static final RegistryObject<Item> STAND_CORE_ITEM = ITEMS.register("stand_core",
            () -> new BlockItem(STAND_CORE.get(), new Item.Properties()));
    public static final RegistryObject<BlockEntityType<StandCoreBlockEntity>> STAND_CORE_BE = BLOCK_ENTITIES.register("stand_core",
            () -> BlockEntityType.Builder.of(StandCoreBlockEntity::new, STAND_CORE.get()).build(null));
    public static final RegistryObject<MenuType<StandMenu>> STAND_MENU = MENUS.register("stand",
            () -> IForgeMenuType.create(StandMenu::new));

    public static final RegistryObject<Block> URNE_VOTE = BLOCKS.register("urne_vote",
            () -> new UrneVoteBlock(BlockBehaviour.Properties.of().strength(2f).requiresCorrectToolForDrops().noOcclusion()));
    public static final RegistryObject<Item> URNE_VOTE_ITEM = ITEMS.register("urne_vote",
            () -> new BlockItem(URNE_VOTE.get(), new Item.Properties()));
    public static final RegistryObject<BlockEntityType<UrneVoteBlockEntity>> URNE_BE = BLOCK_ENTITIES.register("urne_vote",
            () -> BlockEntityType.Builder.of(UrneVoteBlockEntity::new, URNE_VOTE.get()).build(null));
    public static final RegistryObject<Item> BULLETIN = ITEMS.register("bulletin_vote",
            () -> new BulletinItem(new Item.Properties()));
    public static final RegistryObject<MenuType<ElectionMenu>> ELECTION_MENU = MENUS.register("election",
            () -> IForgeMenuType.create(ElectionMenu::new));

    public static final RegistryObject<Block> BORNE_DUEL = BLOCKS.register("borne_duel",
            () -> new BorneDuelBlock(BlockBehaviour.Properties.of().strength(3f).requiresCorrectToolForDrops().lightLevel(s -> 7)));
    public static final RegistryObject<Item> BORNE_DUEL_ITEM = ITEMS.register("borne_duel",
            () -> new BlockItem(BORNE_DUEL.get(), new Item.Properties()));
    public static final RegistryObject<MenuType<DuelKitMenu>> DUEL_MENU = MENUS.register("duel",
            () -> IForgeMenuType.create(DuelKitMenu::new));
    public static final RegistryObject<Block> ARENE = BLOCKS.register("bloc_arene",
            () -> new AreneBlock(BlockBehaviour.Properties.of().strength(4f).requiresCorrectToolForDrops().lightLevel(s -> 8)));
    public static final RegistryObject<Item> ARENE_ITEM = ITEMS.register("bloc_arene",
            () -> new BlockItem(ARENE.get(), new Item.Properties()));
    public static final RegistryObject<Block> PRET = BLOCKS.register("bloc_pret",
            () -> new PretBlock(BlockBehaviour.Properties.of().strength(3f).requiresCorrectToolForDrops().lightLevel(s -> 6)));
    public static final RegistryObject<Item> PRET_ITEM = ITEMS.register("bloc_pret",
            () -> new BlockItem(PRET.get(), new Item.Properties()));
    public static final RegistryObject<Block> SPECTATEUR = BLOCKS.register("bloc_spectateur",
            () -> new SpectateurBlock(BlockBehaviour.Properties.of().strength(3f).requiresCorrectToolForDrops().lightLevel(s -> 9)));
    public static final RegistryObject<Item> SPECTATEUR_ITEM = ITEMS.register("bloc_spectateur",
            () -> new BlockItem(SPECTATEUR.get(), new Item.Properties()));

    public static final RegistryObject<Block> CORRUPTION = BLOCKS.register("corruption",
            () -> new CorruptionBlock(BlockBehaviour.Properties.of().strength(1f)));
    public static final RegistryObject<Item> CORRUPTION_ITEM = ITEMS.register("corruption",
            () -> new BlockItem(CORRUPTION.get(), new Item.Properties()));
    public static final RegistryObject<Item> PURIFICATEUR = ITEMS.register("purificateur",
            () -> new PurificateurItem(new Item.Properties().durability(16)));
    public static final RegistryObject<Item> CORRUPTION_BOUTEILLE = ITEMS.register("corruption_bouteille",
            () -> new Item(new Item.Properties()) {
                @Override public boolean isFoil(ItemStack s) { return true; }
            });
    public static final RegistryObject<Item> CORRUPTION_DISTILLEE = ITEMS.register("corruption_distillee",
            () -> new Item(new Item.Properties()) {
                @Override public boolean isFoil(ItemStack s) { return true; }
            });
    public static final RegistryObject<EntityType<GlitchMob>> GLITCH = ENTITIES.register("glitch",
            () -> EntityType.Builder.of(GlitchMob::new, MobCategory.MONSTER).sized(0.6f, 1.95f).clientTrackingRange(8).build("glitch"));
    public static final RegistryObject<Item> GLITCH_EGG = ITEMS.register("glitch_spawn_egg",
            () -> new net.minecraftforge.common.ForgeSpawnEggItem(GLITCH, 0xAA00AA, 0x00CCCC, new Item.Properties()));
    public static final RegistryObject<EntityType<GlitchSkeleton>> GLITCH_SKELETON = ENTITIES.register("glitch_skeleton",
            () -> EntityType.Builder.of(GlitchSkeleton::new, MobCategory.MONSTER).sized(0.6f, 1.99f).clientTrackingRange(8).build("glitch_skeleton"));
    public static final RegistryObject<Item> GLITCH_SKELETON_EGG = ITEMS.register("glitch_skeleton_spawn_egg",
            () -> new net.minecraftforge.common.ForgeSpawnEggItem(GLITCH_SKELETON, 0x55446A, 0x00CCCC, new Item.Properties()));
    public static final RegistryObject<BlockEntityType<CorruptionBlockEntity>> CORRUPTION_BE = BLOCK_ENTITIES.register("corruption",
            () -> BlockEntityType.Builder.of(CorruptionBlockEntity::new, CORRUPTION.get()).build(null));

    public static final RegistryObject<Block> STABILISATEUR = BLOCKS.register("stabilisateur",
            () -> new StabilisateurBlock(BlockBehaviour.Properties.of().strength(4f, 12f).requiresCorrectToolForDrops()));
    public static final RegistryObject<Item> STABILISATEUR_ITEM = ITEMS.register("stabilisateur",
            () -> new BlockItem(STABILISATEUR.get(), new Item.Properties()));
    public static final RegistryObject<BlockEntityType<StabilisateurBlockEntity>> STABILISATEUR_BE = BLOCK_ENTITIES.register("stabilisateur",
            () -> BlockEntityType.Builder.of(StabilisateurBlockEntity::new, STABILISATEUR.get()).build(null));
    public static final RegistryObject<Item> STABILISATEUR_CHARGE = ITEMS.register("stabilisateur_charge",
            () -> new StabilisateurChargeItem(new Item.Properties()));
    public static final RegistryObject<Item> ESSENCE_PURIFIANTE = ITEMS.register("essence_purifiante",
            () -> new Item(new Item.Properties()) {
                @Override public boolean isFoil(ItemStack s) { return true; }
            });
    public static final RegistryObject<Item> SERUM_PURIFICATION = ITEMS.register("serum_purification",
            () -> new SerumItem(new Item.Properties().stacksTo(16)));
    public static final RegistryObject<Item> SERUM_MAJEUR = ITEMS.register("serum_majeur",
            () -> new SerumItem(new Item.Properties().stacksTo(4), true));

    public static final RegistryObject<Block> TOTEM_VILLAGE = BLOCKS.register("totem_village",
            () -> new TotemVillageBlock(BlockBehaviour.Properties.of().strength(6f, 1200f).lightLevel(s -> 8).noOcclusion()));
    public static final RegistryObject<Item> TOTEM_VILLAGE_ITEM = ITEMS.register("totem_village",
            () -> new BlockItem(TOTEM_VILLAGE.get(), new Item.Properties()) {
                @Override public boolean isFoil(ItemStack s) { return true; }
            });
    public static final RegistryObject<BlockEntityType<TotemVillageBlockEntity>> TOTEM_VILLAGE_BE = BLOCK_ENTITIES.register("totem_village",
            () -> BlockEntityType.Builder.of(TotemVillageBlockEntity::new, TOTEM_VILLAGE.get()).build(null));

    public static final RegistryObject<EntityType<Microbe>> MICROBE = ENTITIES.register("microbe",
            () -> EntityType.Builder.of(Microbe::new, MobCategory.CREATURE).sized(0.3f, 0.3f).clientTrackingRange(6).build("microbe"));
    public static final RegistryObject<Item> MICROBE_EGG = ITEMS.register("microbe_spawn_egg",
            () -> new net.minecraftforge.common.ForgeSpawnEggItem(MICROBE, 0x49C24A, 0xE0413A, new Item.Properties()));
    public static final RegistryObject<Item> EPUISETTE = ITEMS.register("epuisette_microbes",
            () -> new EpuisetteItem(new Item.Properties().durability(64)));
    public static final RegistryObject<Item> CARNET = ITEMS.register("carnet_microbes",
            () -> new CarnetItem(new Item.Properties().stacksTo(1)));
    public static final RegistryObject<Block> POT_MICROPS = BLOCKS.register("pot_microps",
            () -> new PotMicropsBlock(BlockBehaviour.Properties.of().strength(0.4f).sound(net.minecraft.world.level.block.SoundType.GLASS).noOcclusion()));
    public static final RegistryObject<Item> POT_MICROPS_ITEM = ITEMS.register("pot_microps",
            () -> new PotMicropsItem(new Item.Properties().stacksTo(1)));
    public static final RegistryObject<BlockEntityType<PotMicropsBlockEntity>> POT_MICROPS_BE = BLOCK_ENTITIES.register("pot_microps",
            () -> BlockEntityType.Builder.of(PotMicropsBlockEntity::new, POT_MICROPS.get()).build(null));
    public static final RegistryObject<Block> VIVARIUM = BLOCKS.register("vivarium",
            () -> new VivariumBlock(BlockBehaviour.Properties.of().strength(1.5f).sound(net.minecraft.world.level.block.SoundType.GLASS).noOcclusion()));
    public static final RegistryObject<Item> VIVARIUM_ITEM = ITEMS.register("vivarium",
            () -> new BlockItem(VIVARIUM.get(), new Item.Properties()));
    public static final RegistryObject<EntityType<BallonEntity>> BALLON_ENTITY = ENTITIES.register("ballon",
            () -> EntityType.Builder.<BallonEntity>of(BallonEntity::new, MobCategory.MISC).sized(0.5f, 0.5f).clientTrackingRange(8).updateInterval(2).build("ballon"));
    public static final RegistryObject<Item> BALLON_ITEM = ITEMS.register("ballon",
            () -> new BallonItem(new Item.Properties()));
    public static final RegistryObject<Item> PINCE = ITEMS.register("pince_microps",
            () -> new PinceItem(new Item.Properties().stacksTo(1)));
    public static final RegistryObject<Block> CAISSE = BLOCKS.register("caisse_microps",
            () -> new CaisseBlock(BlockBehaviour.Properties.of().strength(0.6f).sound(net.minecraft.world.level.block.SoundType.WOOD).noOcclusion()));
    public static final RegistryObject<Item> CAISSE_ITEM = ITEMS.register("caisse_microps",
            () -> new CaisseItem(new Item.Properties().stacksTo(16)));
    public static final RegistryObject<BlockEntityType<CaisseBlockEntity>> CAISSE_BE = BLOCK_ENTITIES.register("caisse_microps",
            () -> BlockEntityType.Builder.of(CaisseBlockEntity::new, CAISSE.get()).build(null));
    public static final RegistryObject<Block> EMBALLEUR = BLOCKS.register("emballeur_microps",
            () -> new EmballeurBlock(BlockBehaviour.Properties.of().strength(1.2f).sound(net.minecraft.world.level.block.SoundType.WOOD).noOcclusion()));
    public static final RegistryObject<Item> EMBALLEUR_ITEM = ITEMS.register("emballeur_microps",
            () -> new BlockItem(EMBALLEUR.get(), new Item.Properties()));
    public static final RegistryObject<Item> CROCS = ITEMS.register("crocs",
            () -> new Item(new Item.Properties()));
    public static final RegistryObject<Block> CROP_HERBE = BLOCKS.register("crop_herbe",
            () -> new CropHerbeBlock(BlockBehaviour.Properties.copy(net.minecraft.world.level.block.Blocks.WHEAT)));
    public static final RegistryObject<Item> HERBE_CROCS = ITEMS.register("herbe_crocs",
            () -> new net.minecraft.world.item.ItemNameBlockItem(CROP_HERBE.get(), new Item.Properties()));
    public static final RegistryObject<Block> TABLE_CROCS = BLOCKS.register("table_crocs",
            () -> new TableACrocsBlock(BlockBehaviour.Properties.of().strength(1.5f).sound(net.minecraft.world.level.block.SoundType.WOOD).noOcclusion()));
    public static final RegistryObject<Item> TABLE_CROCS_ITEM = ITEMS.register("table_crocs",
            () -> new BlockItem(TABLE_CROCS.get(), new Item.Properties()));
    public static final RegistryObject<BlockEntityType<TableCrocsBlockEntity>> TABLE_CROCS_BE = BLOCK_ENTITIES.register("table_crocs",
            () -> BlockEntityType.Builder.of(TableCrocsBlockEntity::new, TABLE_CROCS.get()).build(null));
    public static final RegistryObject<Item> PINCE_CUISINE = ITEMS.register("pince_cuisine",
            () -> new PinceCuisineItem(new Item.Properties().stacksTo(1)));
    public static final RegistryObject<Block> FOUR_CROCS = BLOCKS.register("four_crocs",
            () -> new FourACrocsBlock(BlockBehaviour.Properties.of().strength(2.5f).requiresCorrectToolForDrops().noOcclusion()
                    .lightLevel(st -> st.getValue(FourACrocsBlock.LIT) ? 11 : 0)));
    public static final RegistryObject<Item> FOUR_CROCS_ITEM = ITEMS.register("four_crocs",
            () -> new BlockItem(FOUR_CROCS.get(), new Item.Properties()));
    public static final RegistryObject<BlockEntityType<FourACrocsBlockEntity>> FOUR_CROCS_BE = BLOCK_ENTITIES.register("four_crocs",
            () -> BlockEntityType.Builder.of(FourACrocsBlockEntity::new, FOUR_CROCS.get()).build(null));
    public static final RegistryObject<Item> MOULE_GARNI = ITEMS.register("moule_garni",
            () -> new Item(new Item.Properties().stacksTo(1)));
    public static final RegistryObject<EntityType<MouleEntity>> MOULE_ENTITE = ENTITIES.register("moule_garni",
            () -> EntityType.Builder.<MouleEntity>of(MouleEntity::new, MobCategory.MISC).sized(0.45f, 0.2f).clientTrackingRange(10).build("moule_garni"));
    public static final RegistryObject<EntityType<GamelleEntity>> GAMELLE = ENTITIES.register("gamelle",
            () -> EntityType.Builder.<GamelleEntity>of(GamelleEntity::new, MobCategory.MISC).sized(0.5f, 0.4f).clientTrackingRange(8).build("gamelle"));
    public static final RegistryObject<Item> GAMELLE_ITEM = ITEMS.register("gamelle",
            () -> new GamelleItem(new Item.Properties()));
    public static final RegistryObject<Item> PIECE_GLUANTE = ITEMS.register("piece_gluante",
            () -> new Item(new Item.Properties()) { @Override public boolean isFoil(ItemStack s) { return true; } });
    public static final RegistryObject<Item> OEUF_MICROP = ITEMS.register("oeuf_microp",
            () -> new OeufMicropItem(new Item.Properties().stacksTo(16)));

    public static final RegistryObject<EntityType<DecorationEntity>> DECORATION = ENTITIES.register("decoration",
            () -> EntityType.Builder.<DecorationEntity>of(DecorationEntity::new, MobCategory.MISC).sized(0.6f, 0.6f).clientTrackingRange(8).build("decoration"));
    public static final RegistryObject<Item> DECO_MAISON = ITEMS.register("deco_maison", () -> new Item(new Item.Properties()));
    public static final RegistryObject<Item> DECO_FONTAINE = ITEMS.register("deco_fontaine", () -> new Item(new Item.Properties()));
    public static final RegistryObject<Item> DECO_TOBOGGAN = ITEMS.register("deco_toboggan", () -> new Item(new Item.Properties()));
    public static final RegistryObject<Item> DECO_CHAMPI = ITEMS.register("deco_champignon", () -> new Item(new Item.Properties()));
    public static final RegistryObject<Item> DECO_ARBRE = ITEMS.register("deco_arbre", () -> new Item(new Item.Properties()));
    public static final RegistryObject<Item> DECO_ROCHER = ITEMS.register("deco_rocher", () -> new Item(new Item.Properties()));
    public static final RegistryObject<Item> DECO_PLAGE = ITEMS.register("deco_plage", () -> new Item(new Item.Properties()));
    public static final RegistryObject<Item> DECO_TAPIS = ITEMS.register("deco_tapis", () -> new Item(new Item.Properties()));
    public static final RegistryObject<Item> DECO_ETANG = ITEMS.register("deco_etang", () -> new Item(new Item.Properties()));
    public static final RegistryObject<Item> DECO_CHEMIN = ITEMS.register("deco_chemin", () -> new Item(new Item.Properties()));
    public static final RegistryObject<Block> TABLE_DECO = BLOCKS.register("table_decoration",
            () -> new TableDecorationBlock(BlockBehaviour.Properties.of().strength(1.5f).sound(net.minecraft.world.level.block.SoundType.WOOD).noOcclusion()));
    public static final RegistryObject<Item> TABLE_DECO_ITEM = ITEMS.register("table_decoration",
            () -> new BlockItem(TABLE_DECO.get(), new Item.Properties()));
    public static final RegistryObject<BlockEntityType<TableDecorationBlockEntity>> TABLE_DECO_BE = BLOCK_ENTITIES.register("table_decoration",
            () -> BlockEntityType.Builder.of(TableDecorationBlockEntity::new, TABLE_DECO.get()).build(null));
    public static final RegistryObject<Block> TABLE_SCAN = BLOCKS.register("table_scan",
            () -> new TableScanBlock(BlockBehaviour.Properties.of().strength(1.5f).sound(net.minecraft.world.level.block.SoundType.METAL).noOcclusion()));
    public static final RegistryObject<Item> TABLE_SCAN_ITEM = ITEMS.register("table_scan",
            () -> new BlockItem(TABLE_SCAN.get(), new Item.Properties()));
    public static final RegistryObject<BlockEntityType<TableScanBlockEntity>> TABLE_SCAN_BE = BLOCK_ENTITIES.register("table_scan",
            () -> BlockEntityType.Builder.of(TableScanBlockEntity::new, TABLE_SCAN.get()).build(null));

    public static final RegistryObject<Item> GELEE_MICROP = ITEMS.register("gelee_microp", () -> new Item(new Item.Properties()));
    public static final RegistryObject<Item> SPORE_LUMINEUSE = ITEMS.register("spore_lumineuse", () -> new Item(new Item.Properties()));
    public static final RegistryObject<Item> ECLAT_PRISMATIQUE = ITEMS.register("eclat_prismatique",
            () -> new Item(new Item.Properties()) { @Override public boolean isFoil(ItemStack s) { return true; } });
    public static final RegistryObject<Item> POUSSIERE_ETOILE = ITEMS.register("poussiere_etoile",
            () -> new Item(new Item.Properties()) { @Override public boolean isFoil(ItemStack s) { return true; } });
    public static final RegistryObject<Item> PERLE_ABYSSALE = ITEMS.register("perle_abyssale",
            () -> new Item(new Item.Properties()) { @Override public boolean isFoil(ItemStack s) { return true; } });
    public static final RegistryObject<Item> REMEDE = ITEMS.register("remede_microps",
            () -> new RemedeItem(new Item.Properties()));
    public static final RegistryObject<Item> VITAMINE = ITEMS.register("vitamine_lunaire",
            () -> new VitamineItem(new Item.Properties()));
    public static final RegistryObject<Item> CROCS_MIEL = ITEMS.register("crocs_miel", () -> new Item(new Item.Properties()));
    public static final RegistryObject<Item> CROCS_DORE = ITEMS.register("crocs_dore", () -> new Item(new Item.Properties()));
    public static final RegistryObject<Item> CROCS_MARIN = ITEMS.register("crocs_marin", () -> new Item(new Item.Properties()));
    public static final RegistryObject<Item> NECTAR_LUNAIRE = ITEMS.register("nectar_lunaire",
            () -> new Item(new Item.Properties()) { @Override public boolean isFoil(ItemStack s) { return true; } });
    public static final RegistryObject<Item> KIT_SABLE = ITEMS.register("kit_sable",
            () -> new KitSolItem(VivariumBlock.SOL_SABLE, "Les Joueurs et les Vifs y sont plus heureux.", new Item.Properties()));
    public static final RegistryObject<Item> KIT_BASSIN = ITEMS.register("kit_bassin",
            () -> new KitSolItem(VivariumBlock.SOL_BASSIN, "Compte comme de l'eau : le paradis des Otaries.", new Item.Properties()));
    public static final RegistryObject<Item> KIT_COPEAUX = ITEMS.register("kit_copeaux",
            () -> new KitSolItem(VivariumBlock.SOL_COPEAUX, "Bébés et œufs s'y développent plus vite.", new Item.Properties()));
    public static final RegistryObject<Item> KIT_FLEURI = ITEMS.register("kit_fleuri",
            () -> new KitSolItem(VivariumBlock.SOL_FLEURI, "+6 de bonheur pour tous les Microps du bloc.", new Item.Properties()));
    public static final RegistryObject<Item> CHAPEAU_COURONNE = ITEMS.register("chapeau_couronne", () -> new ChapeauItem(ChapeauxModel.COURONNE, new Item.Properties()));
    public static final RegistryObject<Item> CHAPEAU_NOEUD = ITEMS.register("chapeau_noeud", () -> new ChapeauItem(ChapeauxModel.NOEUD, new Item.Properties()));
    public static final RegistryObject<Item> CHAPEAU_BERET = ITEMS.register("chapeau_beret", () -> new ChapeauItem(ChapeauxModel.BERET, new Item.Properties()));
    public static final RegistryObject<Item> CHAPEAU_LUNETTES = ITEMS.register("chapeau_lunettes", () -> new ChapeauItem(ChapeauxModel.LUNETTES, new Item.Properties()));
    public static final RegistryObject<Item> CHAPEAU_HAUT = ITEMS.register("chapeau_haut_de_forme", () -> new ChapeauItem(ChapeauxModel.HAUT_DE_FORME, new Item.Properties()));
    public static final RegistryObject<Item> MEDAILLON = ITEMS.register("medaillon_microps",
            () -> new MedaillonItem(new Item.Properties()));
    public static final RegistryObject<EntityType<PortailEntity>> PORTAIL_ENTITE = ENTITIES.register("portail_microps_entite",
            () -> EntityType.Builder.<PortailEntity>of(PortailEntity::new, MobCategory.MISC).sized(1.0f, 1.9f).clientTrackingRange(10).build("portail_microps_entite"));
    public static final RegistryObject<Item> PORTAIL_MICROPS_ITEM = ITEMS.register("portail_microps",
            () -> new PortailItem(new Item.Properties()));
    public static final RegistryObject<Block> PORTAIL_MICROPS = BLOCKS.register("portail_microps",
            () -> new PortailMicropsBlock(BlockBehaviour.Properties.of().strength(2.5f).lightLevel(s -> 9).noOcclusion().sound(net.minecraft.world.level.block.SoundType.AMETHYST)));
    public static final RegistryObject<BlockEntityType<PortailBlockEntity>> PORTAIL_BE = BLOCK_ENTITIES.register("portail_microps",
            () -> BlockEntityType.Builder.of(PortailBlockEntity::new, PORTAIL_MICROPS.get()).build(null));

    public static final RegistryObject<EntityType<ScanStationEntity>> SCAN_STATION = ENTITIES.register("scan_station",
            () -> EntityType.Builder.<ScanStationEntity>of(ScanStationEntity::new, MobCategory.MISC).sized(0.6f, 0.35f).clientTrackingRange(8).build("scan_station"));
    public static final RegistryObject<Item> STATION_SCAN_ITEM = ITEMS.register("station_scan",
            () -> new ScanStationItem(new Item.Properties()));

    public static final RegistryObject<EntityType<NidEntity>> NID = ENTITIES.register("nid_douillet",
            () -> EntityType.Builder.<NidEntity>of(NidEntity::new, MobCategory.MISC).sized(0.8f, 0.4f).clientTrackingRange(8).build("nid_douillet"));
    public static final RegistryObject<Item> NID_ITEM = ITEMS.register("nid_douillet",
            () -> new NidItem(new Item.Properties()));

    public static final RegistryObject<EntityType<UtilityEntity>> UTILITY_ENTITE = ENTITIES.register("utilitaire",
            () -> EntityType.Builder.<UtilityEntity>of(UtilityEntity::new, MobCategory.MISC).sized(0.6f, 0.9f).clientTrackingRange(8).build("utilitaire"));
    public static final RegistryObject<Item> DISTRIBUTEUR_ITEM = ITEMS.register("distributeur_crocs",
            () -> new UtilityItem(UtilityEntity.DISTRIBUTEUR, "Remplit automatiquement les gamelles proches en Crocs.", new Item.Properties()));
    public static final RegistryObject<Item> LAMPE_SPORES_ITEM = ITEMS.register("lampe_spores",
            () -> new UtilityItem(UtilityEntity.LAMPE, "Halo apaisant : élève le bonheur des Microps proches.", new Item.Properties()));
    public static final RegistryObject<Item> INCUBATEUR_ITEM = ITEMS.register("incubateur",
            () -> new UtilityItem(UtilityEntity.INCUBATEUR, "Couve les œufs posés à proximité (3× plus vite).", new Item.Properties()));
    public static final RegistryObject<Item> BORNE_FERTILITE_ITEM = ITEMS.register("borne_fertilite",
            () -> new UtilityItem(UtilityEntity.FERTILITE, "Accélère la recharge de ponte des Microps proches.", new Item.Properties()));
    public static final RegistryObject<Block> DISTRIBUTEUR = BLOCKS.register("distributeur_crocs",
            () -> new UtilityBlock(UtilityBlock.Kind.DISTRIBUTEUR, BlockBehaviour.Properties.of().strength(1.5f).sound(net.minecraft.world.level.block.SoundType.WOOD).noOcclusion()));
    public static final RegistryObject<Block> LAMPE_SPORES = BLOCKS.register("lampe_spores",
            () -> new UtilityBlock(UtilityBlock.Kind.LAMPE, BlockBehaviour.Properties.of().strength(0.8f).lightLevel(s -> 15).sound(net.minecraft.world.level.block.SoundType.GLASS).noOcclusion()));
    public static final RegistryObject<Block> INCUBATEUR = BLOCKS.register("incubateur",
            () -> new UtilityBlock(UtilityBlock.Kind.INCUBATEUR, BlockBehaviour.Properties.of().strength(1.5f).lightLevel(s -> 6).sound(net.minecraft.world.level.block.SoundType.WOOD).noOcclusion()));
    public static final RegistryObject<Block> BORNE_FERTILITE = BLOCKS.register("borne_fertilite",
            () -> new UtilityBlock(UtilityBlock.Kind.FERTILITE, BlockBehaviour.Properties.of().strength(1.8f).lightLevel(s -> 7).sound(net.minecraft.world.level.block.SoundType.AMETHYST).noOcclusion()));
    public static final RegistryObject<BlockEntityType<EmballeurBlockEntity>> EMBALLEUR_BE = BLOCK_ENTITIES.register("emballeur",
            () -> BlockEntityType.Builder.of(EmballeurBlockEntity::new, EMBALLEUR.get()).build(null));
    public static final RegistryObject<BlockEntityType<UtilityBlockEntity>> UTILITY_BE = BLOCK_ENTITIES.register("utility",
            () -> BlockEntityType.Builder.of(UtilityBlockEntity::new, DISTRIBUTEUR.get(), LAMPE_SPORES.get(), INCUBATEUR.get(), BORNE_FERTILITE.get()).build(null));
    public static final RegistryObject<Block> BOUTIQUE = BLOCKS.register("boutique",
            () -> new BoutiqueBlock(BlockBehaviour.Properties.of().strength(2f).sound(net.minecraft.world.level.block.SoundType.WOOD).noOcclusion()));
    public static final RegistryObject<Item> BOUTIQUE_ITEM = ITEMS.register("boutique", () -> new BlockItem(BOUTIQUE.get(), new Item.Properties()));
    public static final RegistryObject<EntityType<AssistantVillager>> ASSISTANT = ENTITIES.register("assistant",
            () -> EntityType.Builder.of(AssistantVillager::new, MobCategory.MISC).sized(0.6f, 1.95f).clientTrackingRange(10).build("assistant"));
    public static final RegistryObject<Item> ASSISTANT_EGG = ITEMS.register("assistant_spawn_egg",
            () -> new net.minecraftforge.common.ForgeSpawnEggItem(ASSISTANT, 0xEAE6DA, 0x7A5CC8, new Item.Properties()));
    public static final RegistryObject<EntityType<DecretCarteEntity>> DECRET_CARTE = ENTITIES.register("decret_carte",
            () -> EntityType.Builder.<DecretCarteEntity>of(DecretCarteEntity::new, MobCategory.MISC)
                    .sized(0.55f, 0.9f).clientTrackingRange(10).build("decret_carte"));
    public static final RegistryObject<Item> CARTE_DECRET = ITEMS.register("carte_decret",
            () -> new Item(new Item.Properties().stacksTo(1)));
    public static final RegistryObject<EntityType<KaelenBoss>> KAELEN_BOSS = ENTITIES.register("kaelen_boss",
            () -> EntityType.Builder.of(KaelenBoss::new, MobCategory.MONSTER).sized(1.7f, 3.4f)
                    .clientTrackingRange(10).fireImmune().build("kaelen_boss"));
    public static final RegistryObject<Item> PAGE_ARRACHEE = ITEMS.register("page_arrachee",
            () -> new PageItem(new Item.Properties().stacksTo(16).rarity(net.minecraft.world.item.Rarity.UNCOMMON), true,
                    "tooltip.nexus.page_arrachee", "tooltip.nexus.page_arrachee2"));
    public static final RegistryObject<Item> PAGE_JOURNAL = ITEMS.register("page_journal",
            () -> new PageItem(new Item.Properties().stacksTo(1).rarity(net.minecraft.world.item.Rarity.EPIC), true,
                    "tooltip.nexus.page_journal", "tooltip.nexus.page_journal2"));

    public static final RegistryObject<EntityType<CaravaneEntity>> CARAVANE = ENTITIES.register("caravane",
            () -> EntityType.Builder.of(CaravaneEntity::new, MobCategory.MISC).sized(2.2f, 1.9f).clientTrackingRange(10).build("caravane"));
    public static final RegistryObject<EntityType<NegociantVillager>> NEGOCIANT = ENTITIES.register("negociant",
            () -> EntityType.Builder.of(NegociantVillager::new, MobCategory.MISC).sized(0.6f, 1.95f).clientTrackingRange(10).build("negociant"));
    public static final RegistryObject<Item> TICKET_LOTERIE = ITEMS.register("ticket_loterie",
            () -> new PageItem(new Item.Properties().stacksTo(16), false, "tooltip.nexus.ticket_loterie"));
    public static final RegistryObject<Block> BORNE_LOTERIE = BLOCKS.register("borne_loterie",
            () -> new BorneLoterieBlock(BlockBehaviour.Properties.of().strength(2f).sound(net.minecraft.world.level.block.SoundType.WOOD).noOcclusion()));
    public static final RegistryObject<Item> BORNE_LOTERIE_ITEM = ITEMS.register("borne_loterie",
            () -> new BlockItem(BORNE_LOTERIE.get(), new Item.Properties()));

    public static final RegistryObject<Block> PUPITRE_MAIRE = BLOCKS.register("pupitre_maire",
            () -> new PupitreBlock(BlockBehaviour.Properties.of().strength(2f).sound(net.minecraft.world.level.block.SoundType.WOOD).noOcclusion()));
    public static final RegistryObject<Item> PUPITRE_MAIRE_ITEM = ITEMS.register("pupitre_maire", () -> new BlockItem(PUPITRE_MAIRE.get(), new Item.Properties()));

    public static final RegistryObject<CreativeModeTab> NEXUS_TAB = TABS.register("nexus_tab",
            () -> CreativeModeTab.builder()
                    .title(Component.translatable("itemGroup.nexus"))
                    .icon(() -> new ItemStack(ASTREON.get()))
                    .displayItems((params, output) -> {
                        output.accept(ASTREON.get());
                        output.accept(AUTEL_ITEM.get());
                        output.accept(RENFORCEUR.get());
                        output.accept(DEMATERIALISATEUR.get());
                        output.accept(ANNULATEUR.get());
                        output.accept(CLE_DONJON.get());
                        output.accept(DETECTEUR_ITEM.get());
                        output.accept(LOOTBOX.get());
                        output.accept(LOOTBOX_EDITOR_ITEM.get());
                        output.accept(URNE_VOTE_ITEM.get());
                        output.accept(BULLETIN.get());
                        output.accept(PUPITRE_MAIRE_ITEM.get());
                        output.accept(PAGE_ARRACHEE.get());
                        output.accept(PAGE_JOURNAL.get());
                        output.accept(BORNE_LOTERIE_ITEM.get());
                        output.accept(ARDENT_ORE_ITEM.get());
                        output.accept(ECLAT_ARDENT.get());
                        output.accept(RESERVOIR_LAVE_ITEM.get());
                        output.accept(FONDEUR_ARDENT_ITEM.get());
                        output.accept(PORTE_MOTIF_ITEM.get());
                        output.accept(MOTIF_VIERGE.get());
                        output.accept(MOTIF_LINGOT.get());
                        output.accept(MOTIF_LAME.get());
                        output.accept(MOTIF_PIOCHE.get());
                        output.accept(MOTIF_NYOXITE.get());
                        output.accept(NYOXITE_COLOSSE.get());
                        output.accept(NYOXITE_ZEPHYR.get());
                        output.accept(NYOXITE_SALAMANDRE.get());
                        output.accept(NYOXITE_VIE.get());
                        output.accept(NYOXITE_SPECTRE.get());
                        output.accept(NYOXITE_ABYSSE.get());
                        output.accept(NYOXITE_TROUBLE.get());
                        output.accept(LINGOT_ARDENT.get());
                        output.accept(LAME_ARDENTE.get());
                        output.accept(TETE_PIOCHE_ARDENTE.get());
                        output.accept(EPEE_ARDENTE.get());
                        output.accept(PIOCHE_ARDENTE.get());
                        output.accept(PIECE.get());
                        output.accept(CENTIME.get());
                        output.accept(BORNE_DUEL_ITEM.get());
                        output.accept(ARENE_ITEM.get());
                        output.accept(PRET_ITEM.get());
                        output.accept(SPECTATEUR_ITEM.get());
                        output.accept(CORRUPTION_ITEM.get());
                        output.accept(PURIFICATEUR.get());
                        output.accept(CORRUPTION_BOUTEILLE.get());
                        output.accept(CORRUPTION_DISTILLEE.get());
                        output.accept(GLITCH_EGG.get());
                        output.accept(GLITCH_SKELETON_EGG.get());
                        output.accept(STABILISATEUR_ITEM.get());
                        output.accept(STABILISATEUR_CHARGE.get());
                        output.accept(ESSENCE_PURIFIANTE.get());
                        output.accept(SERUM_PURIFICATION.get());
                        output.accept(SERUM_MAJEUR.get());
                        output.accept(TOTEM_VILLAGE_ITEM.get());
                        output.accept(MICROBE_EGG.get());
                        output.accept(EPUISETTE.get());
                        output.accept(CARNET.get());
                        output.accept(POT_MICROPS_ITEM.get());
                        output.accept(VIVARIUM_ITEM.get());
                        output.accept(BALLON_ITEM.get());
                        output.accept(PINCE.get());
                        output.accept(CAISSE_ITEM.get());
                        output.accept(EMBALLEUR_ITEM.get());
                        output.accept(CROCS.get());
                        output.accept(HERBE_CROCS.get());
                        output.accept(TABLE_CROCS_ITEM.get());
                        output.accept(FOUR_CROCS_ITEM.get());
                        output.accept(PINCE_CUISINE.get());
                        output.accept(GAMELLE_ITEM.get());
                        output.accept(PIECE_GLUANTE.get());
                        output.accept(OEUF_MICROP.get());
                        output.accept(TABLE_DECO_ITEM.get());
                        output.accept(STATION_SCAN_ITEM.get());
                        output.accept(PORTAIL_MICROPS_ITEM.get());
                        output.accept(GELEE_MICROP.get());
                        output.accept(SPORE_LUMINEUSE.get());
                        output.accept(ECLAT_PRISMATIQUE.get());
                        output.accept(POUSSIERE_ETOILE.get());
                        output.accept(PERLE_ABYSSALE.get());
                        output.accept(NECTAR_LUNAIRE.get());
                        output.accept(CROCS_MIEL.get());
                        output.accept(CROCS_DORE.get());
                        output.accept(CROCS_MARIN.get());
                        output.accept(REMEDE.get());
                        output.accept(VITAMINE.get());
                        output.accept(NID_ITEM.get());
                        output.accept(KIT_SABLE.get());
                        output.accept(KIT_BASSIN.get());
                        output.accept(KIT_COPEAUX.get());
                        output.accept(KIT_FLEURI.get());
                        output.accept(MEDAILLON.get());
                        output.accept(CHAPEAU_COURONNE.get());
                        output.accept(CHAPEAU_NOEUD.get());
                        output.accept(CHAPEAU_BERET.get());
                        output.accept(CHAPEAU_LUNETTES.get());
                        output.accept(CHAPEAU_HAUT.get());
                        output.accept(DISTRIBUTEUR_ITEM.get());
                        output.accept(LAMPE_SPORES_ITEM.get());
                        output.accept(INCUBATEUR_ITEM.get());
                        output.accept(BORNE_FERTILITE_ITEM.get());
                        output.accept(BOUTIQUE_ITEM.get());
                        output.accept(NYXITE_ORE_ITEM.get());
                        output.accept(NYXITE.get());
                        output.accept(CORDE.get());
                        output.accept(CISEAUX.get());
                        output.accept(PRISMA.get());
                        output.accept(PRISMA_STAND_ITEM.get());
                        output.accept(MARQUEUR_LIEU.get());
                        output.accept(PILIER_NEXUS_ITEM.get());
                        output.accept(PILIER_ANCRAGE_ITEM.get());
                        output.accept(ARTEFACT_AURORE.get());
                        output.accept(ARTEFACT_ABYSSE.get());
                        output.accept(ARTEFACT_GLACIER.get());
                        output.accept(ARTEFACT_SYLVE.get());
                    })
                    .build());

    public NexusMod() {
        IEventBus bus = FMLJavaModLoadingContext.get().getModEventBus();
        ITEMS.register(bus);
        BLOCKS.register(bus);
        BLOCK_ENTITIES.register(bus);
        MENUS.register(bus);
        ENTITIES.register(bus);
        EFFECTS.register(bus);
        SOUNDS.register(bus);
        bus.addListener(this::onAttributes);
        bus.addListener(this::onCommonSetup);
        bus.addListener(this::onSpawnPlacements);
        TABS.register(bus);
        NexusNetwork.register();
        net.minecraftforge.fml.ModLoadingContext.get().registerConfig(net.minecraftforge.fml.config.ModConfig.Type.COMMON, NexusConfig.SPEC);
    }

    private void onAttributes(net.minecraftforge.event.entity.EntityAttributeCreationEvent e) {
        e.put(MERCHANT.get(), Villager.createAttributes().build());
        e.put(GLITCH.get(), net.minecraft.world.entity.monster.Zombie.createAttributes().build());
        e.put(GLITCH_SKELETON.get(), net.minecraft.world.entity.monster.Skeleton.createAttributes().build());
        e.put(ASSISTANT.get(), AssistantVillager.createAttributes().build());
        e.put(KAELEN_BOSS.get(), KaelenBoss.createAttributes().build());
        e.put(CARAVANE.get(), CaravaneEntity.createAttributes().build());
        e.put(NEGOCIANT.get(), NegociantVillager.createAttributes().build());
        e.put(MICROBE.get(), Microbe.attributes().build());
    }

    private void onSpawnPlacements(net.minecraftforge.event.entity.SpawnPlacementRegisterEvent e) {
        e.register(MICROBE.get(),
                net.minecraft.world.entity.SpawnPlacements.Type.ON_GROUND,
                net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                (type, level, reason, pos, rand) ->
                        level.getBlockState(pos.below()).is(net.minecraft.tags.BlockTags.ANIMALS_SPAWNABLE_ON)
                                && level.getRawBrightness(pos, 0) > 8,
                net.minecraftforge.event.entity.SpawnPlacementRegisterEvent.Operation.OR);
    }

    private void onCommonSetup(net.minecraftforge.fml.event.lifecycle.FMLCommonSetupEvent e) {
        e.enqueueWork(() -> net.minecraftforge.common.brewing.BrewingRecipeRegistry.addRecipe(
                new net.minecraftforge.common.brewing.IBrewingRecipe() {
                    @Override public boolean isInput(ItemStack s) {
                        return s.is(net.minecraft.world.item.Items.POTION)
                                && net.minecraft.world.item.alchemy.PotionUtils.getPotion(s) == net.minecraft.world.item.alchemy.Potions.WATER;
                    }
                    @Override public boolean isIngredient(ItemStack s) { return s.is(CORRUPTION_BOUTEILLE.get()); }
                    @Override public ItemStack getOutput(ItemStack input, ItemStack ingredient) {
                        return isInput(input) && isIngredient(ingredient) ? new ItemStack(CORRUPTION_DISTILLEE.get()) : ItemStack.EMPTY;
                    }
                }));
    }
}
