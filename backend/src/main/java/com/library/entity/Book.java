package com.library.entity;

import com.baomidou.mybatisplus.annotation.*;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import lombok.Data;

@Data
@TableName("books")
public class Book {

    @TableId(type = IdType.AUTO)
    private Long id;

    @NotBlank(message = "书名不能为空")
    private String title;

    private String author;

    private String isbn;

    private String publisher;

    private Long categoryId;

    @Min(value = 0, message = "库存不能为负数")
    private Integer totalStock;

    private Integer availableStock;

    private String description;

    private String coverUrl;

    @TableField(fill = FieldFill.INSERT)
    private String createdAt;

    @TableField(fill = FieldFill.INSERT_UPDATE)
    private String updatedAt;

    @TableField(exist = false)
    private String categoryName;
}
