package com.sky.mapper;

import com.sky.entity.SetmealDish;
import org.apache.ibatis.annotations.Mapper;

import java.util.List;

@Mapper
public interface SetmealDishMapper {

    /**
     * 根据套餐id查询套餐和菜品的关联关系
     * @param dishIds
     * @return
     */
    List<Long> getSetmealIdsByDishIds(List<Long> dishIds);

    /**
     * 批量插入套餐和菜品的关联关系
     * @param setmealDishs
     */
    void insertBatch(List<SetmealDish> setmealDishs);

    /**
     * 根据套餐id删除套餐和菜品的关联关系
     * @param id
     */
    void deleteBySetmealId(Long id);
}
