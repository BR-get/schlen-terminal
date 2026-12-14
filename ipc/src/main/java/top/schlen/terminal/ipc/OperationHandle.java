package top.schlen.terminal.ipc;

import android.os.Parcel;
import android.os.Parcelable;

public final class OperationHandle implements Parcelable {
    public final String operationId;

    public OperationHandle(String operationId) {
        this.operationId = operationId;
    }

    protected OperationHandle(Parcel in) {
        operationId = in.readString();
    }

    @Override
    public int describeContents() {
        return 0;
    }

    @Override
    public void writeToParcel(Parcel dest, int flags) {
        dest.writeString(operationId);
    }

    public static final Creator<OperationHandle> CREATOR = new Creator<OperationHandle>() {
        @Override
        public OperationHandle createFromParcel(Parcel in) {
        String operationId = in.readString();
        return new OperationHandle(operationId);
        }

        @Override
        public OperationHandle[] newArray(int size) {
            return new OperationHandle[size];
        }
    };
}
