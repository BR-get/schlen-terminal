package top.schlen.terminal.ipc;

import android.os.Parcel;
import android.os.Parcelable;

public final class CreateInstanceRequest implements Parcelable {
    public final String name;
    public final String distro;
    public final String environmentProfileRef;
    public final String idempotencyKey;

    public CreateInstanceRequest(String name, String distro, String environmentProfileRef, String idempotencyKey) {
        this.name = name;
        this.distro = distro;
        this.environmentProfileRef = environmentProfileRef;
        this.idempotencyKey = idempotencyKey;
    }

    protected CreateInstanceRequest(Parcel in) {
        name = in.readString();
        distro = in.readString();
        environmentProfileRef = in.readString();
        idempotencyKey = in.readString();
    }

    @Override
    public int describeContents() {
        return 0;
    }

    @Override
    public void writeToParcel(Parcel dest, int flags) {
        dest.writeString(name);
        dest.writeString(distro);
        dest.writeString(environmentProfileRef);
        dest.writeString(idempotencyKey);
    }

    public static final Creator<CreateInstanceRequest> CREATOR = new Creator<CreateInstanceRequest>() {
        @Override
        public CreateInstanceRequest createFromParcel(Parcel in) {
        String name = in.readString();
        String distro = in.readString();
        String environmentProfileRef = in.readString();
        String idempotencyKey = in.readString();
        return new CreateInstanceRequest(name, distro, environmentProfileRef, idempotencyKey);
        }

        @Override
        public CreateInstanceRequest[] newArray(int size) {
            return new CreateInstanceRequest[size];
        }
    };
}
