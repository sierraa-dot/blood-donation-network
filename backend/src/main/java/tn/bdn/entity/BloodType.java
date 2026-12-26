package tn.bdn.entity;

import java.util.EnumSet;
import java.util.Set;

public enum BloodType {
    A_POSITIVE, A_NEGATIVE, B_POSITIVE, B_NEGATIVE,
    AB_POSITIVE, AB_NEGATIVE, O_POSITIVE, O_NEGATIVE;

    public boolean canDonateTo(BloodType recipient) {
        return COMPATIBLE_RECIPIENTS.get(this).contains(recipient);
    }

    private static final java.util.Map<BloodType, Set<BloodType>> COMPATIBLE_RECIPIENTS = java.util.Map.of(
            O_NEGATIVE, EnumSet.allOf(BloodType.class),
            O_POSITIVE, EnumSet.of(O_POSITIVE, A_POSITIVE, B_POSITIVE, AB_POSITIVE),
            A_NEGATIVE, EnumSet.of(A_NEGATIVE, A_POSITIVE, AB_NEGATIVE, AB_POSITIVE),
            A_POSITIVE, EnumSet.of(A_POSITIVE, AB_POSITIVE),
            B_NEGATIVE, EnumSet.of(B_NEGATIVE, B_POSITIVE, AB_NEGATIVE, AB_POSITIVE),
            B_POSITIVE, EnumSet.of(B_POSITIVE, AB_POSITIVE),
            AB_NEGATIVE, EnumSet.of(AB_NEGATIVE, AB_POSITIVE),
            AB_POSITIVE, EnumSet.of(AB_POSITIVE)
    );
}
