package com.sgt.common.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.sgt.common.entity.Product;
import org.apache.ibatis.annotations.Mapper;

@Mapper
public interface ProductMapper extends BaseMapper<Product> {
}
