package dev.vellum.mobtracker;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class MobTrackerCatalogTest {
    @Test
    void resolvesBossDecorationsAndGroupsSlayerTiers() {
        assertEquals("ashfang", MobTrackerCatalog.identify("﴾ [Lv200] Ashfang 50M❤ ﴿").key());
        assertEquals("end stone protector",
                MobTrackerCatalog.identify("﴾ [Lv100] Endstone Protector 5M❤ ﴿").key());
        assertEquals("revenant horror", MobTrackerCatalog.identify("☠ Revenant Horror 1.5M❤").key());
        assertEquals("revenant horror", MobTrackerCatalog.identify("☠ Atoned Horror 10M❤").key());
        assertEquals("voidgloom seraph", MobTrackerCatalog.identify("☠ Voidgloom Seraph IV 210M❤").key());
        assertEquals(1, MobTrackerCatalog.search("voidgloom seraph").size());
        assertNull(MobTrackerCatalog.identify("[Lv100] Zealot Bruiser Shop"));
    }
}
