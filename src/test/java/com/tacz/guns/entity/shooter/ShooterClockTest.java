package com.tacz.guns.entity.shooter;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class ShooterClockTest {
    @Test
    void resyncAfterLongSessionPreservesCooldownAndShotHistory() {
        var data = new ShooterDataHolder();
        long origin = data.baseTimestamp;
        data.syncClientShootClock(origin + 100);
        data.lastShootTimestamp = data.toServerShootTimestamp(599_900);
        data.shootTimestamp = data.toServerShootTimestamp(600_000);

        data.syncClientShootClock(origin + 600_140);
        assertEquals(40, data.toServerShootTimestamp(0) - data.shootTimestamp);
        assertEquals(100, data.toServerShootTimestamp(60) - data.shootTimestamp);
        assertEquals(origin + 600_100, data.baseTimestamp + data.shootTimestamp);
        assertEquals(origin + 600_000, data.baseTimestamp + data.lastShootTimestamp);
    }

    @Test
    void repeatedSyncDoesNotAccumulateOffsetsOrChangeUnsetShots() {
        var data = new ShooterDataHolder();
        long origin = data.baseTimestamp;
        assertEquals(20, data.toServerShootTimestamp(20));
        data.syncClientShootClock(origin + 500);
        data.syncClientShootClock(origin + 800);
        assertEquals(820, data.toServerShootTimestamp(20));
        assertEquals(-1, data.shootTimestamp);
        assertEquals(-1, data.lastShootTimestamp);
    }
}
