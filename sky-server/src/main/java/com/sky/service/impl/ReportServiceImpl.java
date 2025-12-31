package com.sky.service.impl;

import com.sky.dto.GoodsSalesDTO;
import com.sky.dto.OrdersReportDTO;
import com.sky.dto.TurnoverDateDTO;
import com.sky.dto.UserDTO;
import com.sky.mapper.OrderMapper;
import com.sky.service.ReportService;
import com.sky.service.WorkspaceService;
import com.sky.vo.*;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang.StringUtils;
import org.apache.poi.xssf.usermodel.XSSFRow;
import org.apache.poi.xssf.usermodel.XSSFShape;
import org.apache.poi.xssf.usermodel.XSSFSheet;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
@Slf4j
public class ReportServiceImpl implements ReportService {


    @Autowired
    private OrderMapper orderMapper;
    @Autowired
    private WorkspaceService workspaceService;

    /**
     * 营业额统计
     * @param begin
     * @param end
     * @return
     */
    @Override
    public TurnoverReportVO getTurnoverStatistics(LocalDate begin, LocalDate end){
        if (begin.isAfter(end)){
            throw new RuntimeException("开始时间不能大于结束时间");
        }
        // 查询数据库获取按日期分组的营业额数据
        List<TurnoverDateDTO> turnoverDataList = orderMapper.getTurnoverByDateRange(
                begin.atStartOfDay(),
                end.atTime(23, 59, 59)
        );

        //设置从begin到end的日期
        List<LocalDate> dateList = new ArrayList<>();
        //设置营业额数据
        List<Double> turnoverList = new ArrayList<>();

        // 在循环外预处理数据
        Map<LocalDate, Double> turnoverMap = turnoverDataList.stream().
                collect(Collectors.toMap(TurnoverDateDTO::getOrderDate, TurnoverDateDTO::getTurnover));

        //遍历将日期放入dateList
        for (LocalDate date = begin; !date.isAfter(end); date = date.plusDays(1)) {
            dateList.add(date);

            // 查找对应日期的营业额数据
            Double turnover = turnoverMap.getOrDefault(date, 0.0);
            turnoverList.add(turnover);
        }

        // 构建返回结果
        return TurnoverReportVO.builder()
                .dateList(StringUtils.join(dateList, ","))
                .turnoverList(StringUtils.join(turnoverList, ","))
                .build();
    }

    /**
     * 用户统计
     * @param begin
     * @param end
     * @return
     */
    @Override
    public UserReportVO getUserStatistics (LocalDate begin, LocalDate end){
        if (begin.isAfter(end)){
            throw new RuntimeException("开始时间不能大于结束时间");
        }
        // 查询数据库获取按日期分组的用户数据
        List<UserDTO> userDataList = orderMapper.getUserDataByDateRange(
                begin.atStartOfDay(),
                end.atTime(23, 59, 59)
        );
        //查询从前端传递的日期的第一天之前一共有多少用户
        Integer totalUser = orderMapper.countUserByDateRange(begin.atStartOfDay());

        //设置从begin到end的日期
        List<LocalDate> dateList = new ArrayList<>();
        //设置用户数据
        List<Integer> newUserList = new ArrayList<>();
        List<Integer> totalUserList = new ArrayList<>();

        // 在循环外预处理数据
        Map<LocalDate, Integer> userMap = userDataList.stream().
                collect(Collectors.toMap(UserDTO::getCreateTime, UserDTO::getNewUser));

        //遍历将日期放入dateList
        for (LocalDate date = begin; !date.isAfter(end); date = date.plusDays(1)) {
            dateList.add(date);
            // 获取对应日期的新增用户数
            Integer newUser = userMap.getOrDefault(date, 0);
            newUserList.add(newUser);
            // 获取对应日期的总用户数
            totalUser += newUser;
            totalUserList.add(totalUser);
        }
        return UserReportVO.builder()
                .dateList(StringUtils.join(dateList, ","))
                .newUserList(StringUtils.join(newUserList, ","))
                .totalUserList(StringUtils.join(totalUserList, ","))
                .build();
    }

    /**
     * 订单统计
     * @param begin
     * @param end
     * @return
     */
    @Override
    public OrderReportVO getOrderStatistics(LocalDate begin, LocalDate end){
        if (begin.isAfter(end)){
            throw new RuntimeException("开始时间不能大于结束时间");
        }
        //根据日期查询所有订单数据
        List<OrdersReportDTO> ordersAllReportList = orderMapper.getOrdersAllByDateRange(
                begin.atStartOfDay(),
                end.atTime(23, 59, 59)
        );
        //根据日期查询有效订单数据
        List<OrdersReportDTO> ordersvldReportList = orderMapper.getOrdersvldByDateRange(
                begin.atStartOfDay(),
                end.atTime(23, 59, 59)
        );

        //在外循环外预处理数据
        //所有订单数据
        Map<LocalDate, Integer> ordersAllReportMap = ordersAllReportList.stream().
                collect(Collectors.toMap(OrdersReportDTO::getDate, OrdersReportDTO::getOrderCount));
        //有效订单数据
        Map<LocalDate, Integer> ordersvldReportMap = ordersvldReportList.stream().
                collect(Collectors.toMap(OrdersReportDTO::getDate, OrdersReportDTO::getOrderCount));

        //创建list封装日期与两种订单数据
        List<LocalDate> dateList = new ArrayList<>();
        List<Integer> ordersAllCountList = new ArrayList<>();
        List<Integer> ordersvldCountList = new ArrayList<>();

        //设置有效订单总数与所有订单总数的初始值
        Integer totalOrdersAllCount = 0;
        Integer totalOrdersvldCount = 0;

        //循环获取日期与订单数据
        for (LocalDate date = begin; !date.isAfter(end); date = date.plusDays(1)) {
            dateList.add(date);
            ordersAllCountList.add(ordersAllReportMap.getOrDefault(date, 0));
            ordersvldCountList.add(ordersvldReportMap.getOrDefault(date, 0));
            totalOrdersAllCount += ordersAllReportMap.getOrDefault(date, 0);
            totalOrdersvldCount += ordersvldReportMap.getOrDefault(date, 0);
        }

        Double orderCompletionRate;

        //根据有效订单数计算订单完成率
        if(totalOrdersvldCount != 0 && totalOrdersAllCount != 0){
                    orderCompletionRate = (double)  totalOrdersvldCount / totalOrdersAllCount;
        }else{
            orderCompletionRate = 0.0;
        }

        return OrderReportVO.builder()
                .dateList(StringUtils.join(dateList, ","))
                .orderCountList(StringUtils.join(ordersAllCountList, ","))
                .validOrderCountList(StringUtils.join(ordersvldCountList, ","))
                .totalOrderCount(totalOrdersAllCount)
                .validOrderCount(totalOrdersvldCount)
                .orderCompletionRate(orderCompletionRate)
                .build();
    }

    /**
     * 销量排名
     * @param begin
     * @param end
     * @return
     */
    @Override
    public SalesTop10ReportVO getSalesTop10(LocalDate begin, LocalDate end) {
        LocalDateTime beginTime = begin.atStartOfDay();
        LocalDateTime endTime = end.atTime(23, 59, 59);

        // 查询销量前十的商品数据
        List<GoodsSalesDTO> salesTop10List = orderMapper.getSalesTop10(beginTime, endTime);

        // 获取商品名称与销量封装到两个列表中
        List<String> names = salesTop10List.stream().map(GoodsSalesDTO::getName).collect(Collectors.toList());
        List<Integer> numbers = salesTop10List.stream().map(GoodsSalesDTO::getNumber).collect(Collectors.toList());

        //封装返回数据
        return SalesTop10ReportVO.builder()
                .nameList(StringUtils.join(names, ","))
                .numberList(StringUtils.join(numbers, ","))
                .build();
    }

    public void exportBusinessData(HttpServletResponse response){
        //查询数据库中营业数据--近30天的数据
        LocalDate dateBegin = LocalDate.now().minusDays(30);
        LocalDate dateEnd = LocalDate.now().minusDays(1);

        //查询概览数据
        BusinessDataVO businessDataVO = workspaceService.getBusinessData(LocalDateTime.of(dateBegin, LocalTime.MIN), LocalDateTime.of(dateEnd, LocalTime.MIN));

        //通过poi将数据写入Excel表中
        InputStream in = this.getClass().getClassLoader().getResourceAsStream("template/运营数据报表模板.xlsx");

        try {
            //基于模板文件创建一个excel文件
            XSSFWorkbook excel = new XSSFWorkbook(in);

            //获取表格文件的Sheet标签页
            XSSFSheet Sheet = excel.getSheet("Sheet1");

            //填充表格数据--时间
            Sheet.getRow(1).getCell(1).setCellValue("时间:" + dateBegin + "至" + dateEnd);

            //获得第四行
            XSSFRow row = Sheet.getRow(3);
            row.getCell(2).setCellValue(businessDataVO.getTurnover());//营业额
            row.getCell(4).setCellValue(businessDataVO.getOrderCompletionRate());//订单完成率
            row.getCell(6).setCellValue(businessDataVO.getNewUsers());//新增用户数

            //获得第五行
            row = Sheet.getRow(4);
            row.getCell(2).setCellValue(businessDataVO.getValidOrderCount());//有效订单数
            row.getCell(4).setCellValue(businessDataVO.getUnitPrice());//平局客单价


            //填充明细数据
            for(int i = 0 ; i<30 ; i++){
                LocalDate date = dateBegin.plusDays(i);
                //查询某一天的数据
                BusinessDataVO businessData = workspaceService.getBusinessData(LocalDateTime.of(date, LocalTime.MIN), LocalDateTime.of(date, LocalTime.MAX));

                XSSFRow dataRow = Sheet.getRow(7 + i);
                dataRow.getCell(1).setCellValue(date.toString());//日期
                dataRow.getCell(2).setCellValue(businessData.getTurnover());//营业额
                dataRow.getCell(3).setCellValue(businessData.getValidOrderCount());//有效订单数
                dataRow.getCell(4).setCellValue(businessData.getOrderCompletionRate());//订单完成率
                dataRow.getCell(5).setCellValue(businessData.getUnitPrice());//平均客单价单价
                dataRow.getCell(6).setCellValue(businessData.getNewUsers());//新增用户数
            }

            //通过输出流将Excel文件下载到客户端
            OutputStream out = response.getOutputStream();
            excel.write(out);

            //关闭资源
            out.close();
            excel.close();
        } catch (IOException e) {
            e.printStackTrace();
        }
    }
}
