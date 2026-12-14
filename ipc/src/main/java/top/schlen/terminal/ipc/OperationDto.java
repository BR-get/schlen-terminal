package top.schlen.terminal.ipc;

import android.os.Parcel;
import android.os.Parcelable;

public final class OperationDto implements Parcelable {
    public final String id;
    public final String type;
    public final String targetType;
    public final String targetId;
    public final String status;
    public final int progress;
    public final String progressLabel;
    public final long createdAt;
    public final long updatedAt;
    public final long startedAt;
    public final long finishedAt;
    public final String requestedBy;
    public final String idempotencyKey;
    public final boolean cancelRequested;
    public final String errorCode;
    public final String errorMessage;
    public final String resumePayloadRef;
    public final String resultRef;
    public final int protocolVersion;

    public OperationDto(String id, String type, String targetType, String targetId, String status, int progress, String progressLabel, long createdAt, long updatedAt, long startedAt, long finishedAt, String requestedBy, String idempotencyKey, boolean cancelRequested, String errorCode, String errorMessage, String resumePayloadRef, String resultRef, int protocolVersion) {
        this.id = id;
        this.type = type;
        this.targetType = targetType;
        this.targetId = targetId;
        this.status = status;
        this.progress = progress;
        this.progressLabel = progressLabel;
        this.createdAt = createdAt;
        this.updatedAt = updatedAt;
        this.startedAt = startedAt;
        this.finishedAt = finishedAt;
        this.requestedBy = requestedBy;
        this.idempotencyKey = idempotencyKey;
        this.cancelRequested = cancelRequested;
        this.errorCode = errorCode;
        this.errorMessage = errorMessage;
        this.resumePayloadRef = resumePayloadRef;
        this.resultRef = resultRef;
        this.protocolVersion = protocolVersion;
    }

    protected OperationDto(Parcel in) {
        id = in.readString();
        type = in.readString();
        targetType = in.readString();
        targetId = in.readString();
        status = in.readString();
        progress = in.readInt();
        progressLabel = in.readString();
        createdAt = in.readLong();
        updatedAt = in.readLong();
        startedAt = in.readLong();
        finishedAt = in.readLong();
        requestedBy = in.readString();
        idempotencyKey = in.readString();
        cancelRequested = in.readInt() != 0;
        errorCode = in.readString();
        errorMessage = in.readString();
        resumePayloadRef = in.readString();
        resultRef = in.readString();
        protocolVersion = in.readInt();
    }

    @Override
    public int describeContents() {
        return 0;
    }

    @Override
    public void writeToParcel(Parcel dest, int flags) {
        dest.writeString(id);
        dest.writeString(type);
        dest.writeString(targetType);
        dest.writeString(targetId);
        dest.writeString(status);
        dest.writeInt(progress);
        dest.writeString(progressLabel);
        dest.writeLong(createdAt);
        dest.writeLong(updatedAt);
        dest.writeLong(startedAt);
        dest.writeLong(finishedAt);
        dest.writeString(requestedBy);
        dest.writeString(idempotencyKey);
        dest.writeInt(cancelRequested ? 1 : 0);
        dest.writeString(errorCode);
        dest.writeString(errorMessage);
        dest.writeString(resumePayloadRef);
        dest.writeString(resultRef);
        dest.writeInt(protocolVersion);
    }

    public static final Creator<OperationDto> CREATOR = new Creator<OperationDto>() {
        @Override
        public OperationDto createFromParcel(Parcel in) {
        String id = in.readString();
        String type = in.readString();
        String targetType = in.readString();
        String targetId = in.readString();
        String status = in.readString();
        int progress = in.readInt();
        String progressLabel = in.readString();
        long createdAt = in.readLong();
        long updatedAt = in.readLong();
        long startedAt = in.readLong();
        long finishedAt = in.readLong();
        String requestedBy = in.readString();
        String idempotencyKey = in.readString();
        boolean cancelRequested = in.readInt() != 0;
        String errorCode = in.readString();
        String errorMessage = in.readString();
        String resumePayloadRef = in.readString();
        String resultRef = in.readString();
        int protocolVersion = in.readInt();
        return new OperationDto(id, type, targetType, targetId, status, progress, progressLabel, createdAt, updatedAt, startedAt, finishedAt, requestedBy, idempotencyKey, cancelRequested, errorCode, errorMessage, resumePayloadRef, resultRef, protocolVersion);
        }

        @Override
        public OperationDto[] newArray(int size) {
            return new OperationDto[size];
        }
    };
}
