package com.cms.Enum;

/** The stages a paper certificate goes through, in order. */
public enum CertificateStatus {
    REQUESTED("Requested"),
    PRINTED("Printed"),
    SIGNED("Signed"),
    READY("Ready for collection"),
    COLLECTED("Collected");

    private final String label;

    CertificateStatus(String label) {
        this.label = label;
    }

    public String getLabel() {
        return label;
    }
}
