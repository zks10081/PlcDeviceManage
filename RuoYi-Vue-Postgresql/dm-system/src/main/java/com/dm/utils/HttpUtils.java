package com.dm.utils;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.dm.common.opc.OpcProperties;
import com.dm.common.utils.HttpClientUtils;
import com.dm.common.utils.StringUtils;
import com.dm.device.domain.AlarmInfo;
import com.dm.user.domain.DmUser;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class HttpUtils {

    private static Gson myGson = new Gson();
    /** 发送报警专用：服务端 AlarmInfo.alarmDate 要求 yyyy-MM-dd 格式 */
    private static Gson alarmGson = new GsonBuilder().setDateFormat("yyyy-MM-dd").create();


    public static void sendAlarm(AlarmInfo alarmInfo){
        // 动态读取配置，避免 static 字段在 Spring 绑定配置前已初始化为 null
        String ip = OpcProperties.dispatchIp;
        String port = OpcProperties.dispatchPort;
        String json = alarmGson.toJson(alarmInfo);
        String result = HttpClientUtils.doPost(StringUtils.format("http://{}:{}/device/sendAlarm", ip, port), json);
        System.out.println("发送报警通知响应：" + result);
    }

    public static IPage<DmUser> getUserAll(Map<String, Object> paramMap){
        String ip = OpcProperties.dispatchIp;
        String port = OpcProperties.dispatchPort;
        String str = HttpClientUtils.doGet(StringUtils.format("http://{}:{}/dmUser/queryAll", ip, port), paramMap);

        // 不能用 myGson.fromJson(str, Page.class)：raw type 会让 records 里的元素变成 LinkedTreeMap，
        // 导致同步时 userList.stream() 报 LinkedTreeMap cannot be cast to DmUser。
        // 需手工解析，逐条把 records 转成 DmUser。
        JsonObject json = myGson.fromJson(str, JsonObject.class);
        if (json == null) {
            throw new RuntimeException("同步用户失败：远程接口返回为空或格式错误");
        }
        Page<DmUser> page = new Page<>();
        if (json.has("total") && !json.get("total").isJsonNull()) {
            page.setTotal(json.get("total").getAsLong());
        }
        if (json.has("current") && !json.get("current").isJsonNull()) {
            page.setCurrent(json.get("current").getAsLong());
        }
        if (json.has("size") && !json.get("size").isJsonNull()) {
            page.setSize(json.get("size").getAsLong());
        }
        List<DmUser> records = new ArrayList<>();
        if (json.has("records") && json.get("records").isJsonArray()) {
            for (JsonElement element : json.getAsJsonArray("records")) {
                DmUser user = myGson.fromJson(element, DmUser.class);
                if (user != null) {
                    records.add(user);
                }
            }
        }
        page.setRecords(records);
        return page;
    }

}
