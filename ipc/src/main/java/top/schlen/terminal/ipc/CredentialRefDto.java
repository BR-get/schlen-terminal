package top.schlen.terminal.ipc;

import android.os.Parcel;
import android.os.Parcelable;

public final class CredentialRefDto implements Parcelable {
    public final String id;
    public final String label;
    public final String kind;
    public final String maskedHint;
    public final String keystoreAliasRef;
    public final long createdAt;

    public CredentialRefDto(String id, String label, String kind, String maskedHint, String keystoreAliasRef, long createdAt) {
        this.id = id;
        this.label = label;
        this.kind = kind;
        this.maskedHint = maskedHint;
        this.keystoreAliasRef = keystoreAliasRef;
        this.createdAt = createdAt;
    }

    protected CredentialRefDto(Parcel in) {
        id = in.readString();
        label = in.readString();
        kind = in.readString();
        maskedHint = in.readString();
        keystoreAliasRef = in.readString();
        createdAt = in.readLong();
    }

    @Override
    public int describeContents() {
        return 0;
    }

    @Override
    public void writeToParcel(Parcel dest, int flags) {
        dest.writeString(id);
        dest.writeString(label);
        dest.writeString(kind);
        dest.writeString(maskedHint);
        dest.writeString(keystoreAliasRef);
        dest.writeLong(createdAt);
    }

    public static final Creator<CredentialRefDto> CREATOR = new Creator<CredentialRefDto>() {
        @Override
        public CredentialRefDto createFromParcel(Parcel in) {
        String id = in.readString();
        String label = in.readString();
        String kind = in.readString();
        String maskedHint = in.readString();
        String keystoreAliasRef = in.readString();
        long createdAt = in.readLong();
        return new CredentialRefDto(id, label, kind, maskedHint, keystoreAliasRef, createdAt);
        }

        @Override
        public CredentialRefDto[] newArray(int size) {
            return new CredentialRefDto[size];
        }
    };
}
