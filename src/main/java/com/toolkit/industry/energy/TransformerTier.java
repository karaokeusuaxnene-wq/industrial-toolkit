package com.toolkit.industry.energy;

/** 变压器三档：额定通过功率（W）与自身损耗。 */
public enum TransformerTier {
    BASIC("transformer", 40, 0.05F),
    HV("hv_transformer", 80, 0.04F),
    EHV("ehv_transformer", 480, 0.03F);

    public final String id;
    public final int rate;
    public final float loss;

    TransformerTier(String id, int rate, float loss) {
        this.id = id;
        this.rate = rate;
        this.loss = loss;
    }
}
