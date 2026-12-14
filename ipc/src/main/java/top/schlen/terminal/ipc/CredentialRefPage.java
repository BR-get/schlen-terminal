package top.schlen.terminal.ipc;

import android.os.Parcel;
import android.os.Parcelable;
import java.util.ArrayList;
import java.util.List;

public final class CredentialRefPage implements Parcelable {
    public final List<CredentialRefDto> items;
    public final String nextToken;
    public final int totalHint;

    public CredentialRefPage(List<CredentialRefDto> items, String nextToken, int totalHint) {
        this.items = items;
        this.nextToken = nextToken;
        this.totalHint = totalHint;
    }

    protected CredentialRefPage(Parcel in) {
        items = in.createTypedArrayList(CredentialRefDto.CREATOR);
        nextToken = in.readString();
        totalHint = in.readInt();
    }

    @Override
    public int describeContents() {
        return 0;
    }

    @Override
    public void writeToParcel(Parcel dest, int flags) {
        dest.writeTypedList(items);
        dest.writeString(nextToken);
        dest.writeInt(totalHint);
    }

    public static final Creator<CredentialRefPage> CREATOR = new Creator<CredentialRefPage>() {
        @Override
        public CredentialRefPage createFromParcel(Parcel in) {
        List<CredentialRefDto> items = in.createTypedArrayList(CredentialRefDto.CREATOR);
        String nextToken = in.readString();
        int totalHint = in.readInt();
        return new CredentialRefPage(items, nextToken, totalHint);
        }

        @Override
        public CredentialRefPage[] newArray(int size) {
            return new CredentialRefPage[size];
        }
    };
}
