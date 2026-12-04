package com.course.library.dto;

/** 读者账号管理视图：只含非敏感资料，永不包含密码哈希。 */
public final class ReaderAccountView {
    private final long userId,readerId;
    private final String username,readerNo,name,approvalStatus,approvalNote;
    private final boolean enabled,readerEnabled,deleted;
    public ReaderAccountView(long userId,long readerId,String username,String readerNo,String name,
            String approvalStatus,String approvalNote,boolean enabled,boolean readerEnabled,boolean deleted) {
        this.userId=userId;this.readerId=readerId;this.username=username;this.readerNo=readerNo;this.name=name;
        this.approvalStatus=approvalStatus;this.approvalNote=approvalNote;this.enabled=enabled;this.readerEnabled=readerEnabled;this.deleted=deleted;
    }
    public long getUserId(){return userId;} public long getReaderId(){return readerId;}
    public String getUsername(){return username;} public String getReaderNo(){return readerNo;}
    public String getName(){return name;} public String getApprovalStatus(){return approvalStatus;}
    public String getApprovalNote(){return approvalNote;}
    public boolean isEnabled(){return enabled;} public boolean isReaderEnabled(){return readerEnabled;} public boolean isDeleted(){return deleted;}
    public String getApprovalLabel(){return switch(approvalStatus){case "APPROVED"->"审核通过";case "REJECTED"->"审核拒绝";default->"待审核";};}
}
