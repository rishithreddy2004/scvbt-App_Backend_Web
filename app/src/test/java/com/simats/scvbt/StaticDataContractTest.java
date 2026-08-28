package com.simats.scvbt;

import static org.junit.Assert.*;

import com.simats.scvbt.models.UserRole;
import com.simats.scvbt.utils.StaticData;
import org.junit.Test;

public class StaticDataContractTest {
    @Test public void productHasExactlyTwoRoles() {
        assertArrayEquals(new UserRole[]{UserRole.STUDENT, UserRole.UNIVERSITY}, UserRole.values());
    }

    @Test public void networkConfigurationIsSingleAndComplete() {
        assertEquals("Hardhat Local", StaticData.NETWORK.networkName);
        assertEquals("31337", StaticData.NETWORK.chainId);
        assertTrue(StaticData.NETWORK.testnet);
        assertTrue(StaticData.NETWORK.contractAddress.startsWith("0x"));
        assertEquals(42, StaticData.NETWORK.contractAddress.length());
    }

    @Test public void extendedFeatureDataIsAvailable() {
        assertEquals(4, StaticData.faqs().size());
    }
}
