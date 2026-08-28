package com.simats.scvbt.fragments;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import androidx.annotation.NonNull;
import androidx.fragment.app.Fragment;
import androidx.navigation.fragment.NavHostFragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import com.simats.scvbt.R;
import com.simats.scvbt.adapters.RecordAdapter;
import com.simats.scvbt.databinding.FragmentSimpleDestinationBinding;
import com.simats.scvbt.models.BlockchainBlock;
import com.simats.scvbt.models.BlockchainNetworkConfig;
import com.simats.scvbt.network.ApiData;
import com.simats.scvbt.network.ApiException;
import com.simats.scvbt.network.AuthApi;
import com.simats.scvbt.utils.StaticData;
import org.json.JSONArray;
import org.json.JSONObject;
import java.util.ArrayList;
import java.util.List;

public class ChainFragment extends Fragment {
    private FragmentSimpleDestinationBinding binding;
    private BlockchainNetworkConfig liveNetwork;

    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, ViewGroup container, Bundle state) {
        binding = FragmentSimpleDestinationBinding.inflate(inflater, container, false);
        render(StaticData.NETWORK, new ArrayList<>());
        AuthApi api = AuthApi.get(requireContext());
        api.get("blockchain/network", false, data -> data, new AuthApi.Callback<JSONObject>() {
            @Override public void onSuccess(JSONObject data) {
                liveNetwork = ApiData.network(data);
                if (binding != null) loadBlocks(api, liveNetwork);
            }
            @Override public void onError(ApiException error) {
                if (binding != null) binding.subtitle.setText("Network data unavailable. " + error.getMessage());
            }
        });
        return binding.getRoot();
    }

    private void loadBlocks(AuthApi api, BlockchainNetworkConfig network) {
        api.get("blockchain/blocks?limit=5", false, data -> ApiData.blocks(data.optJSONArray("items")), new AuthApi.Callback<List<BlockchainBlock>>() {
            @Override public void onSuccess(List<BlockchainBlock> blocks) { if (binding != null) render(network, blocks); }
            @Override public void onError(ApiException error) { if (binding != null) render(network, new ArrayList<>()); }
        });
    }

    private void render(BlockchainNetworkConfig network, List<BlockchainBlock> blocks) {
        binding.eyebrow.setText("PUBLIC LEDGER");
        binding.title.setText("Chain activity");
        binding.subtitle.setText(network.networkName + "  |  Chain ID " + network.chainId);
        binding.metrics.setVisibility(View.VISIBLE);
        binding.metricOne.value.setText(blocks.isEmpty() ? "--" : blocks.get(0).number);
        binding.metricOne.label.setText("Block height");
        int credentials = 0; for (BlockchainBlock block : blocks) credentials += block.certificates;
        binding.metricTwo.value.setText(blocks.isEmpty() ? "--" : String.valueOf(credentials));
        binding.metricTwo.label.setText("Recent credentials");
        binding.metricThree.value.setText(network.referenceGasPrice);
        binding.metricThree.label.setText("Gas " + network.gasUnit);
        binding.listTitle.setText("Latest blocks");
        binding.list.setLayoutManager(new LinearLayoutManager(requireContext()));
        binding.list.setHasFixedSize(true);

        List<String> rows = new ArrayList<>();
        for (BlockchainBlock block : blocks) {
            rows.add(block.number + "|" + block.timestamp + "  |  " + block.certificates
                    + " credential transactions|CONFIRMED|block");
        }
        if (blocks.isEmpty()) rows.add("No recent blocks|Live block activity will appear when the backend returns it.||block");
        rows.add("Network health|Validator connectivity and RPC status|OPERATIONAL|network");
        rows.add("Gas estimator|Current reference price: " + network.referenceGasPrice + " " + network.gasUnit + "|OPEN TOOL|settings");
        rows.add("CertificateRegistry|" + compact(network.contractAddress) + "|CONTRACT|block");

        RecordAdapter adapter = new RecordAdapter(rows, position -> {
            int blockCount = blocks.size();
            if (position < blockCount) openBlock(blocks.get(position));
            else if (position == blockCount) open("network");
            else if (position == blockCount + 1) open("gas");
            else open("contract");
        });
        binding.list.setAdapter(adapter);
    }

    private String compact(String address) {
        if (address == null || address.length() < 16) return "";
        return address.substring(0, 10) + "..." + address.substring(address.length() - 6);
    }

    private void open(String target) {
        Bundle args = new Bundle();
        args.putString("feature", target);
        NavHostFragment.findNavController(this).navigate(R.id.featureFragment, args);
    }

    private void openBlock(BlockchainBlock block) {
        Bundle args = new Bundle();
        args.putString("feature", "block_detail");
        args.putString("blockNumber", block.number);
        args.putString("timestamp", block.timestamp);
        args.putString("transactions", String.valueOf(block.transactions));
        args.putString("certificates", String.valueOf(block.certificates));
        args.putString("gasUsed", block.gasUsed);
        args.putString("validator", block.validator);
        NavHostFragment.findNavController(this).navigate(R.id.featureFragment, args);
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
