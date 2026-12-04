# 体温记录

已实现POST/GET `/api/v1/children/{childId}/temperatures` 和GET/PUT/DELETE `/api/v1/temperatures/{id}`。DTO包括temperatureCelsius、measurementSite、measuredAt、可选healthEpisodeId、measurementMethod、deviceName、isEstimated、remark。

measuredAt省略时取儿童当前当地时间；保存原测量部位和数值、当地日期/时区与UTC时间，不进行腋温/耳温/额温换算。30.0–45.0℃是输入防错范围，不是临床正常范围；最多一位小数，未来时间、出生前记录和DST歧义时间拒绝。

每日分别保存latestTemperatureCelsius和maxTemperatureCelsius。兼容Daily temperature_celsius采用**当天最高体温**，页面明确标注。更新跨日重算原日/新日，删除最高值后重算，下游字段不保留旧最大值；删至无记录时NULL，不写0。

没有可靠临床参考时，不根据38.x℃自动写hasFever=true或生成Warning；显式FEVER症状可代表家长报告的发热记录。体温趋势图、家庭快速页和Admin查询仍待实现。
