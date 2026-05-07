package com.library.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;

@Data
@TableName("borrow_records")
public class BorrowRecord {

    @TableId(type = IdType.AUTO)
    private Long id;

    private Long userId;

    private Long bookId;

    private String borrowDate;

    private String dueDate;

    private String returnDate;

    private String status;

    private Integer renewCount;

    @TableField(fill = FieldFill.INSERT)
    private String createdAt;

    @TableField(exist = false)
    private String username;

    @TableField(exist = false)
    private String bookTitle;

    /** 是否逾期（动态计算，不持久化） */
    @TableField(exist = false)
    private Boolean overdue;
}
