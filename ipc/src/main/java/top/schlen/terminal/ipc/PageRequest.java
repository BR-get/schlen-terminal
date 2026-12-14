package top.schlen.terminal.ipc;

import android.os.Parcel;
import android.os.Parcelable;

public final class PageRequest implements Parcelable {
    public final int offset;
    public final int limit;
    public final String filter;

    public PageRequest(int offset, int limit, String filter) {
        this.offset = offset;
        this.limit = limit;
        this.filter = filter;
    }

    protected PageRequest(Parcel in) {
        offset = in.readInt();
        limit = in.readInt();
        filter = in.readString();
    }

    @Override
    public int describeContents() {
        return 0;
    }

    @Override
    public void writeToParcel(Parcel dest, int flags) {
        dest.writeInt(offset);
        dest.writeInt(limit);
        dest.writeString(filter);
    }

    public static final Creator<PageRequest> CREATOR = new Creator<PageRequest>() {
        @Override
        public PageRequest createFromParcel(Parcel in) {
        int offset = in.readInt();
        int limit = in.readInt();
        String filter = in.readString();
        return new PageRequest(offset, limit, filter);
        }

        @Override
        public PageRequest[] newArray(int size) {
            return new PageRequest[size];
        }
    };
}
