package tn.bdn.entity;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import org.junit.jupiter.api.Test;

class BloodTypeTest {
    @Test
    void negativeOCanDonateToEveryBloodType() {
        for (BloodType recipient : BloodType.values()) {
            assertTrue(BloodType.O_NEGATIVE.canDonateTo(recipient));
        }
    }

    @Test
    void positiveABCanDonateOnlyToPositiveAB() {
        assertTrue(BloodType.AB_POSITIVE.canDonateTo(BloodType.AB_POSITIVE));
        assertFalse(BloodType.AB_POSITIVE.canDonateTo(BloodType.O_POSITIVE));
    }

    @Test
    void positiveOCanDonateToPositiveTypesOnly() {
        assertTrue(BloodType.O_POSITIVE.canDonateTo(BloodType.A_POSITIVE));
        assertFalse(BloodType.O_POSITIVE.canDonateTo(BloodType.A_NEGATIVE));
    }
}
