package com.toolkit.industry.energy;

/** 小型无线用电器（面包机、电烤箱、粉碎机、电灯）。 */
public interface WirelessReceiver {
    /** 本 tick 还能接收多少 EU。 */
    int getWirelessRequest();

    /** 接收无线传能器送来的能量。 */
    void acceptWireless(int amount);
}
