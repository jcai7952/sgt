package com.sgt.common.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.sgt.common.entity.UserProfile;
import org.apache.ibatis.annotations.Mapper;

@Mapper
public interface UserProfileMapper extends BaseMapper<UserProfile> {
}
