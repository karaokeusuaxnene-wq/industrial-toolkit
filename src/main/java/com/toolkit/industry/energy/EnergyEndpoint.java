package com.toolkit.industry.energy;

/**
 * 能量端点。单位 EU（1 W = 1 EU/t）。
 * 用电器实现 EnergyEndpoint；发电机实现 Generator；蓄电器实现 Storage。
 */
public interface EnergyEndpoint {
    long getEnergyStored();

    long getMaxEnergyStored();

    /** 用电器本 tick 想要吸收的能量（EU/t 上限 & 缓存剩余空间）。 */
    long getPullRequest();

    /** 用电器接收能量，返回实际接收量。 */
    long acceptEnergy(long amount);

    /** 发电机：从自身缓存取出最多 maxOut 能量输出，返回实际输出。 */
    interface Generator extends EnergyEndpoint {
        @Override
        default long getPullRequest() {
            return 0;
        }

        @Override
        default long acceptEnergy(long amount) {
            return 0;
        }

        long generate(long maxOut);
    }

    /** 蓄电器：可充可放。 */
    interface Storage extends EnergyEndpoint {
        @Override
        default long getPullRequest() {
            return 0;
        }

        @Override
        default long acceptEnergy(long amount) {
            return 0;
        }

        long requestCharge();

        long acceptCharge(long amount);

        long requestDischarge();

        long discharge(long amount);
    }
}
