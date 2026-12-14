package top.schlen.terminal.ipc;

import android.os.Parcel;
import android.os.Parcelable;

public final class ProviderProfileDto implements Parcelable {
    public final String id;
    public final String name;
    public final String baseUrl;
    public final String credentialRefId;
    public final String modelAllowlist;
    public final String realmBinding;
    public final String sourceHeaderPolicy;
    public final String promptHookProfileRef;

    public ProviderProfileDto(String id, String name, String baseUrl, String credentialRefId, String modelAllowlist, String realmBinding, String sourceHeaderPolicy, String promptHookProfileRef) {
        this.id = id;
        this.name = name;
        this.baseUrl = baseUrl;
        this.credentialRefId = credentialRefId;
        this.modelAllowlist = modelAllowlist;
        this.realmBinding = realmBinding;
        this.sourceHeaderPolicy = sourceHeaderPolicy;
        this.promptHookProfileRef = promptHookProfileRef;
    }

    protected ProviderProfileDto(Parcel in) {
        id = in.readString();
        name = in.readString();
        baseUrl = in.readString();
        credentialRefId = in.readString();
        modelAllowlist = in.readString();
        realmBinding = in.readString();
        sourceHeaderPolicy = in.readString();
        promptHookProfileRef = in.readString();
    }

    @Override
    public int describeContents() {
        return 0;
    }

    @Override
    public void writeToParcel(Parcel dest, int flags) {
        dest.writeString(id);
        dest.writeString(name);
        dest.writeString(baseUrl);
        dest.writeString(credentialRefId);
        dest.writeString(modelAllowlist);
        dest.writeString(realmBinding);
        dest.writeString(sourceHeaderPolicy);
        dest.writeString(promptHookProfileRef);
    }

    public static final Creator<ProviderProfileDto> CREATOR = new Creator<ProviderProfileDto>() {
        @Override
        public ProviderProfileDto createFromParcel(Parcel in) {
        String id = in.readString();
        String name = in.readString();
        String baseUrl = in.readString();
        String credentialRefId = in.readString();
        String modelAllowlist = in.readString();
        String realmBinding = in.readString();
        String sourceHeaderPolicy = in.readString();
        String promptHookProfileRef = in.readString();
        return new ProviderProfileDto(id, name, baseUrl, credentialRefId, modelAllowlist, realmBinding, sourceHeaderPolicy, promptHookProfileRef);
        }

        @Override
        public ProviderProfileDto[] newArray(int size) {
            return new ProviderProfileDto[size];
        }
    };
}
