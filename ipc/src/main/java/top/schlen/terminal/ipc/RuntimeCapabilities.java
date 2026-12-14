package top.schlen.terminal.ipc;

import android.os.Bundle;
import android.os.Parcel;
import android.os.Parcelable;
import java.util.ArrayList;
import java.util.List;

public final class RuntimeCapabilities implements Parcelable {
    public final Bundle featureMap;
    public final List<String> supportedEngineIds;
    public final List<String> supportedPluginKinds;
    public final int maxInputBatchBytes;
    public final int maxOutputBatchBytes;
    public final boolean supportsPromptHook;
    public final boolean supportsShizukuBridge;

    public RuntimeCapabilities(Bundle featureMap, List<String> supportedEngineIds, List<String> supportedPluginKinds, int maxInputBatchBytes, int maxOutputBatchBytes, boolean supportsPromptHook, boolean supportsShizukuBridge) {
        this.featureMap = featureMap;
        this.supportedEngineIds = supportedEngineIds;
        this.supportedPluginKinds = supportedPluginKinds;
        this.maxInputBatchBytes = maxInputBatchBytes;
        this.maxOutputBatchBytes = maxOutputBatchBytes;
        this.supportsPromptHook = supportsPromptHook;
        this.supportsShizukuBridge = supportsShizukuBridge;
    }

    protected RuntimeCapabilities(Parcel in) {
        featureMap = in.readBundle(getClass().getClassLoader());
        supportedEngineIds = in.createStringArrayList();
        supportedPluginKinds = in.createStringArrayList();
        maxInputBatchBytes = in.readInt();
        maxOutputBatchBytes = in.readInt();
        supportsPromptHook = in.readInt() != 0;
        supportsShizukuBridge = in.readInt() != 0;
    }

    @Override
    public int describeContents() {
        return 0;
    }

    @Override
    public void writeToParcel(Parcel dest, int flags) {
        dest.writeBundle(featureMap);
        dest.writeStringList(supportedEngineIds);
        dest.writeStringList(supportedPluginKinds);
        dest.writeInt(maxInputBatchBytes);
        dest.writeInt(maxOutputBatchBytes);
        dest.writeInt(supportsPromptHook ? 1 : 0);
        dest.writeInt(supportsShizukuBridge ? 1 : 0);
    }

    public static final Creator<RuntimeCapabilities> CREATOR = new Creator<RuntimeCapabilities>() {
        @Override
        public RuntimeCapabilities createFromParcel(Parcel in) {
        Bundle featureMap = in.readBundle(getClass().getClassLoader());
        List<String> supportedEngineIds = in.createStringArrayList();
        List<String> supportedPluginKinds = in.createStringArrayList();
        int maxInputBatchBytes = in.readInt();
        int maxOutputBatchBytes = in.readInt();
        boolean supportsPromptHook = in.readInt() != 0;
        boolean supportsShizukuBridge = in.readInt() != 0;
        return new RuntimeCapabilities(featureMap, supportedEngineIds, supportedPluginKinds, maxInputBatchBytes, maxOutputBatchBytes, supportsPromptHook, supportsShizukuBridge);
        }

        @Override
        public RuntimeCapabilities[] newArray(int size) {
            return new RuntimeCapabilities[size];
        }
    };
}
