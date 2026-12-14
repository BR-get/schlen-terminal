package top.schlen.terminal.ipc;

import android.os.Parcel;
import android.os.Parcelable;
import java.util.ArrayList;
import java.util.List;

public final class OperationPage implements Parcelable {
    public final List<OperationDto> items;
    public final String nextToken;
    public final int totalHint;

    public OperationPage(List<OperationDto> items, String nextToken, int totalHint) {
        this.items = items;
        this.nextToken = nextToken;
        this.totalHint = totalHint;
    }

    protected OperationPage(Parcel in) {
        items = in.createTypedArrayList(OperationDto.CREATOR);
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

    public static final Creator<OperationPage> CREATOR = new Creator<OperationPage>() {
        @Override
        public OperationPage createFromParcel(Parcel in) {
        List<OperationDto> items = in.createTypedArrayList(OperationDto.CREATOR);
        String nextToken = in.readString();
        int totalHint = in.readInt();
        return new OperationPage(items, nextToken, totalHint);
        }

        @Override
        public OperationPage[] newArray(int size) {
            return new OperationPage[size];
        }
    };
}
