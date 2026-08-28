package com.simats.scvbt.utils;

import com.simats.scvbt.models.BlockchainNetworkConfig;
import com.simats.scvbt.models.FaqItem;

import java.util.Arrays;
import java.util.List;

public final class StaticData {
    public static final BlockchainNetworkConfig NETWORK = new BlockchainNetworkConfig(
            "Hardhat Local",
            "31337",
            "ETH",
            "0x5fbdb2315678afecb367f032d93f642f64180aa3",
            "Hardhat",
            "Gwei",
            "0",
            true);

    public static List<FaqItem> faqs() {
        return Arrays.asList(
                new FaqItem("Is certificate verification free?", "Yes. Reading and checking an existing public certificate record does not submit a blockchain transaction."),
                new FaqItem("Can a certificate be deleted?", "The recorded fingerprint is immutable. An authorized university can revoke a certificate, preserving its history while marking it invalid."),
                new FaqItem("Which blockchain is used?", "This app uses the configured backend network. Local development normally uses Hardhat."),
                new FaqItem("Who can issue certificates?", "Only authorized university accounts can record or revoke certificates."));
    }

    private StaticData() {}
}
