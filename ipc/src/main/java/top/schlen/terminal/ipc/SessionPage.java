package top.schlen.terminal.ipc;

import android.os.Parcel;
import android.os.Parcelable;
import java.util.ArrayList;
import java.util.List;

public final class SessionPage implements Parcelable {
    public final List<SessionDto> items;
    public final String nextToken;
    public final int totalHint;

    public SessionPage(List<SessionDto> items, String nextToken, int totalHint) {
        this.items = items;
        this.nextToken = nextToken;
        this.totalHint = totalHint;
    }

    protected SessionPage(Parcel in) {
        items = in.createTypedArrayList(SessionDto.CREATOR);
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

    public static final Creator<SessionPage> CREATOR = new Creator<SessionPage>() {
        @Override
        public SessionPage createFromParcel(Parcel in) {
        List<SessionDto> items = in.createTypedArrayList(SessionDto.CREATOR);
        String nextToken = in.readString();
        int totalHint = in.readInt();
        return new SessionPage(items, nextToken, totalHint);
        }

        @Override
        public SessionPage[] newArray(int size) {
            return new SessionPage[size];
        }
    };
}
