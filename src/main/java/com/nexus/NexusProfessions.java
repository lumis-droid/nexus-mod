package com.nexus;

import net.minecraft.world.entity.npc.VillagerProfession;

public class NexusProfessions {
    private static final VillagerProfession[] LIST = {
        VillagerProfession.ARMORER, VillagerProfession.LIBRARIAN, VillagerProfession.WEAPONSMITH,
        VillagerProfession.FARMER, VillagerProfession.CLERIC, VillagerProfession.FLETCHER,
        VillagerProfession.BUTCHER, VillagerProfession.TOOLSMITH, VillagerProfession.CARTOGRAPHER
    };
    public static VillagerProfession byIndex(int i) { return LIST[((i % LIST.length) + LIST.length) % LIST.length]; }
    public static int count() { return LIST.length; }
}
