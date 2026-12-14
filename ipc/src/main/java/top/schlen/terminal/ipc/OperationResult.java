package top.schlen.terminal.ipc;

import android.os.Parcel;
import android.os.Parcelable;

public final class OperationResult implements Parcelable {
    public final boolean ok;
    public final String code;
    public final String message;
    public final String operationId;

    public OperationResult(boolean ok, String code, String message, String operationId) {
        this.ok = ok;
        this.code = code;
        this.message = message;
        this.operationId = operationId;
    }

    protected OperationResult(Parcel in) {
        ok = in.readInt() != 0;
        code = in.readString();
        message = in.readString();
        operationId = in.readString();
    }

    @Override
    public int describeContents() {
        return 0;
    }

    @Override
    public void writeToParcel(Parcel dest, int flags) {
        dest.writeInt(ok ? 1 : 0);
        dest.writeString(code);
        dest.writeString(message);
        dest.writeString(operationId);
    }

    public static final Creator<OperationResult> CREATOR = new Creator<OperationResult>() {
        @Override
        public OperationResult createFromParcel(Parcel in) {
        boolean ok = in.readInt() != 0;
        String code = in.readString();
        String message = in.readString();
        String operationId = in.readString();
        return new OperationResult(ok, code, message, operationId);
        }

        @Override
        public OperationResult[] newArray(int size) {
            return new OperationResult[size];
        }
    };
}
