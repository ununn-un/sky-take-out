package mapper;

<!-- 在SetmealDishMapper.xml文件中 -->

<insert id="insertBatch">
    INSERT INTO setmeal_dish 
    (setmeal_id, dish_id, name, price, copies, create_time, update_time, create_user, update_user)
    VALUES
    <foreach collection="list" item="setmealDish" separator=",">
        (#{setmealDish.setmealId}, #{setmealDish.dishId}, #{setmealDish.name}, 
         #{setmealDish.price}, #{setmealDish.copies}, #{setmealDish.createTime}, 
         #{setmealDish.updateTime}, #{setmealDish.createUser}, #{setmealDish.updateUser})
    </foreach>
</insert>