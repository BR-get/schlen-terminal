package top.schlen.terminal.ipc;

import android.os.Parcel;
import android.os.Parcelable;

public final class OpenSessionRequest implements Parcelable {
    public final String title;
    public final String engineRef;
    public final String providerRef;
    public final String instanceRef;
    public final String promptHookProfileRef;
    public final String workingDirRef;
    public final String environmentProfileRef;
    public final String idempotencyKey;

    public OpenSessionRequest(String title, String engineRef, String providerRef, String instanceRef, String promptHookProfileRef, String workingDirRef, String environmentProfileRef, String idempotencyKey) {
        this.title = title;
        this.engineRef = engineRef;
        this.providerRef = providerRef;
        this.instanceRef = instanceRef;
        this.promptHookProfileRef = promptHookProfileRef;
        this.workingDirRef = workingDirRef;
        this.environmentProfileRef = environmentProfileRef;
        this.idempotencyKey = idempotencyKey;
    }

    protected OpenSessionRequest(Parcel in) {
        title = in.readString();
        engineRef = in.readString();
        providerRef = in.readString();
        instanceRef = in.readString();
        promptHookProfileRef = in.readString();
        workingDirRef = in.readString();
        environmentProfileRef = in.readString();
        idempotencyKey = in.readString();
    }

    @Override
    public int describeContents() {
        return 0;
    }

    @Override
    public void writeToParcel(Parcel dest, int flags) {
        dest.writeString(title);
        dest.writeString(engineRef);
        dest.writeString(providerRef);
        dest.writeString(instanceRef);
        dest.writeString(promptHookProfileRef);
        dest.writeString(workingDirRef);
        dest.writeString(environmentProfileRef);
        dest.writeString(idempotencyKey);
    }

    public static final Creator<OpenSessionRequest> CREATOR = new Creator<OpenSessionRequest>() {
        @Override
        public OpenSessionRequest createFromParcel(Parcel in) {
        String title = in.readString();
        String engineRef = in.readString();
        String providerRef = in.readString();
        String instanceRef = in.readString();
        String promptHookProfileRef = in.readString();
        String workingDirRef = in.readString();
        String environmentProfileRef = in.readString();
        String idempotencyKey = in.readString();
        return new OpenSessionRequest(title, engineRef, providerRef, instanceRef, promptHookProfileRef, workingDirRef, environmentProfileRef, idempotencyKey);
        }

        @Override
        public OpenSessionRequest[] newArray(int size) {
            return new OpenSessionRequest[size];
        }
    };
}
