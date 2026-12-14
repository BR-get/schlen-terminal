package top.schlen.terminal.ipc;

import android.os.Parcel;
import android.os.ParcelFileDescriptor;
import android.os.Parcelable;

public final class CredentialSubmitRequest implements Parcelable {
    public final String label;
    public final String kind;
    public final ParcelFileDescriptor readFd;
    public final long expirationUtcMs;

    public CredentialSubmitRequest(String label, String kind, ParcelFileDescriptor readFd, long expirationUtcMs) {
        this.label = label;
        this.kind = kind;
        this.readFd = readFd;
        this.expirationUtcMs = expirationUtcMs;
    }

    protected CredentialSubmitRequest(Parcel in) {
        label = in.readString();
        kind = in.readString();
        readFd = in.readInt() != 0 ? ParcelFileDescriptor.CREATOR.createFromParcel(in) : null;
        expirationUtcMs = in.readLong();
    }

    @Override
    public int describeContents() {
        return 0;
    }

    @Override
    public void writeToParcel(Parcel dest, int flags) {
        dest.writeString(label);
        dest.writeString(kind);
        if (readFd == null) dest.writeInt(0); else { dest.writeInt(1); readFd.writeToParcel(dest, 0); }
        dest.writeLong(expirationUtcMs);
    }

    public static final Creator<CredentialSubmitRequest> CREATOR = new Creator<CredentialSubmitRequest>() {
        @Override
        public CredentialSubmitRequest createFromParcel(Parcel in) {
        String label = in.readString();
        String kind = in.readString();
        ParcelFileDescriptor readFd = in.readInt() != 0 ? ParcelFileDescriptor.CREATOR.createFromParcel(in) : null;
        long expirationUtcMs = in.readLong();
        return new CredentialSubmitRequest(label, kind, readFd, expirationUtcMs);
        }

        @Override
        public CredentialSubmitRequest[] newArray(int size) {
            return new CredentialSubmitRequest[size];
        }
    };
}
