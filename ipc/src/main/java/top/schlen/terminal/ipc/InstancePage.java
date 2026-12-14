package top.schlen.terminal.ipc;

import android.os.Parcel;
import android.os.Parcelable;
import java.util.ArrayList;
import java.util.List;

public final class InstancePage implements Parcelable {
    public final List<InstanceDto> items;
    public final String nextToken;
    public final int totalHint;

    public InstancePage(List<InstanceDto> items, String nextToken, int totalHint) {
        this.items = items;
        this.nextToken = nextToken;
        this.totalHint = totalHint;
    }

    protected InstancePage(Parcel in) {
        items = in.createTypedArrayList(InstanceDto.CREATOR);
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

    public static final Creator<InstancePage> CREATOR = new Creator<InstancePage>() {
        @Override
        public InstancePage createFromParcel(Parcel in) {
        List<InstanceDto> items = in.createTypedArrayList(InstanceDto.CREATOR);
        String nextToken = in.readString();
        int totalHint = in.readInt();
        return new InstancePage(items, nextToken, totalHint);
        }

        @Override
        public InstancePage[] newArray(int size) {
            return new InstancePage[size];
        }
    };
}
