package com.weeklyreport.exception;

import lombok.Getter;

@Getter
public class BusinessException extends RuntimeException {

    private final int code;

    public BusinessException(String message) {
        super(message);
        this.code = 400;
    }

    public BusinessException(int code, String message) {
        super(message);
        this.code = code;
    }

    // ---------- 常用工厂方法 ----------
    public static BusinessException of(String msg) {
        return new BusinessException(msg);
    }

    public static BusinessException workHoursExceeded() {
        return new BusinessException("工时总计超过 168 小时/周上限，请检查填写内容");
    }

    public static BusinessException progressTooShort() {
        return new BusinessException("进展描述不得少于 15 个字符，请补充工作详情");
    }

    public static BusinessException invalidOpportunityCode() {
        return new BusinessException("商机编号格式非法，仅允许大写字母、数字、下划线和短横杠");
    }

    public static BusinessException reportAlreadySubmitted() {
        return new BusinessException("周报已提交，不可重复提交，如需修改请联系 Leader 驳回");
    }
}
