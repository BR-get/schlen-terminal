package top.schlen.terminal.ipc;

import android.os.Parcel;
import android.os.Parcelable;

public final class CreateSnapshotRequest implements Parcelable {
    public final String type;
    public final String targetId;
    public final String destinationMode;
    public final String credentialPolicy;
    public final String idempotencyKey;
    public final String uiConfigJson;

    public CreateSnapshotRequest(String type, String targetId, String destinationMode, String credentialPolicy, String idempotencyKey, String uiConfigJson) {
        this.type = type;
        this.targetId = targetId;
        this.destinationMode = destinationMode;
        this.credentialPolicy = credentialPolicy;
        this.idempotencyKey = idempotencyKey;
        this.uiConfigJson = uiConfigJson;
    }

    protected CreateSnapshotRequest(Parcel in) {
        type = in.readString();
        targetId = in.readString();
        destinationMode = in.readString();
        credentialPolicy = in.readString();
        idempotencyKey = in.readString();
        uiConfigJson = in.readString();
    }

    @Override
    public int describeContents() {
        return 0;
    }

    @Override
    public void writeToParcel(Parcel dest, int flags) {
        dest.writeString(type);
        dest.writeString(targetId);
        dest.writeString(destinationMode);
        dest.writeString(credentialPolicy);
        dest.writeString(idempotencyKey);
        dest.writeString(uiConfigJson);
    }

    public static final Creator<CreateSnapshotRequest> CREATOR = new Creator<CreateSnapshotRequest>() {
        @Override
        public CreateSnapshotRequest createFromParcel(Parcel in) {
        String type = in.readString();
        String targetId = in.readString();
        String destinationMode = in.readString();
        String credentialPolicy = in.readString();
        String idempotencyKey = in.readString();
        String uiConfigJson = in.readString();
        return new CreateSnapshotRequest(type, targetId, destinationMode, credentialPolicy, idempotencyKey, uiConfigJson);
        }

        @Override
        public CreateSnapshotRequest[] newArray(int size) {
            return new CreateSnapshotRequest[size];
        }
    };
}
