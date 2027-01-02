/*!
 * MindPlus
 * DFRobot, 行空板 K10
 */
#include <DFRobot_Iot.h>
#include "unihiker_k10.h"
#include <DFRobot_Task.h>
#include <DFRobot_Servo.h>
#include <DFRobot_NeoPixel.h>
#include <DFRobot_HTTPClient.h>
newTask(loop2);
newTask(loop1);

// 动态变量
String         mind_s_SheBeiMingChen, mind_s_DangQianZhuangTai, mind_s_lux, mind_s_state;
volatile float mind_n_person, mind_n_WuHuoDongFenZhongShu;

// 创建对象
DFRobot_HTTPClient http;
UNIHIKER_K10 k10;
AHT20 aht20;
uint8_t screen_dir=2;
DFRobot_Iot myIot;
Servo servo_P0;
DFRobot_NeoPixel neoPixel_P1;

void DF_send();
void DF_init();
uint32_t rgbToColor(uint8_t r, uint8_t g, uint8_t b);

// 主程序开始
void setup() {
	k10.begin();
	http.init();
	pinMode(P0, INPUT);
	k10.initScreen(screen_dir);
	k10.creatCanvas();
	servo_P0.attach(P0);
	taskStart(loop1);
	DF_init();
	DF_send();
}
void loop() {

}

// 子线程 2 程序开始
void loop2::setup() {
	mind_n_WuHuoDongFenZhongShu = 0;
	mind_s_DangQianZhuangTai = "normal";
}
void loop2::loop() {
	delay(6000);
	if ((digitalRead(P0)==1)) {
		mind_n_WuHuoDongFenZhongShu = 0;
		mind_s_DangQianZhuangTai = "normal";
	}
	else {
		mind_n_WuHuoDongFenZhongShu = (mind_n_WuHuoDongFenZhongShu + 1);
	}
}
// 子线程 1 程序开始
void loop1::setup() {
	servo_P0.angle(abs(0));
	neoPixel_P1.begin(P1, 7);
}
void loop1::loop() {
	// 舵机
	if ((k10.buttonA->isPressed())) {
		servo_P0.angle(abs(90));
		delay(2000);
		servo_P0.angle(abs(0));
	}
	// 灯
	mind_s_lux = k10.readALS();
	if ((mind_s_lux<50)) {
		neoPixel_P1.setRangeColor(0, 4, rgbToColor(round(255), round(180), round(80)));
	}
	else {
		neoPixel_P1.clear();
	}
	if ((mind_n_WuHuoDongFenZhongShu>30)) {
		mind_s_state = "idle";
	}
	else {
		mind_s_state = "normal";
	}
}


// 自定义函数
// 发送到report
void DF_send() {
	http.addParam("device_id", mind_s_SheBeiMingChen);
	http.addParam("person", mind_n_person);
	http.addParam("active", digitalRead(P0));
	http.addParam("idle_minutes", mind_n_WuHuoDongFenZhongShu);
	http.addParam("temp", aht20.getData(AHT20::eAHT20TempC));
	http.addParam("humi", aht20.getData(AHT20::eAHT20HumiRH));
	http.addParam("lux", k10.readALS());
	http.addParam("state", "normal");
	http.POST("http://192.168.2.232:8080/api/report", 10000);
	mind_n_person = 0;
}
// 初始化
void DF_init() {
	mind_s_SheBeiMingChen = "CRAE-01";
	k10.setScreenBackground(0xFFFFFF);
	k10.canvas->canvasText("WiFi连接", 1, 0x0000FF);
	k10.canvas->updateCanvas();
	while (!myIot.wifiStatus()) {
		myIot.wifiConnect("asdf", "88888888");
	}
	k10.canvas->canvasText("WiFi成功", 1, 0x0000FF);
	k10.canvas->canvasText(myIot.getWiFiLocalIP(), 2, 0x0000FF);
	k10.canvas->updateCanvas();
	while (1) {
		myIot.wifiConnect("qwer", "88888888");
		delay(1000);
		if (myIot.wifiStatus()) {
			k10.canvas->canvasText("WiFi成功", 1, 0x0000FF);
			k10.canvas->canvasText(myIot.getWiFiLocalIP(), 2, 0x0000FF);
			k10.canvas->updateCanvas();
		}
		else {
			k10.canvas->canvasText("wifi失败", 1, 0x0000FF);
			k10.canvas->canvasText(myIot.getWiFiLocalIP(), 2, 0x0000FF);
			k10.canvas->updateCanvas();
		}
	}
}


// 静态函数
uint32_t rgbToColor(uint8_t r, uint8_t g, uint8_t b)
{
	return (uint32_t)((((uint32_t)r<<16) | ((uint32_t)g<<8)) | (uint32_t)b);
}