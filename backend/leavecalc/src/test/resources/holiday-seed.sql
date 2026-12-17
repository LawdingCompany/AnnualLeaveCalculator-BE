-- 테스트 컨텍스트(H2)용 공휴일 시드.
-- BE의 HolidayCalendarCache는 기동 시 holidays 테이블을 읽고, 0건이면 fail-fast 하므로
-- contextLoads 테스트에도 최소 공휴일 데이터가 필요합니다. (2024년 공휴일 일부)
INSERT INTO holidays (holiday_date, holiday_name) VALUES ('2024-01-01', '신정');
INSERT INTO holidays (holiday_date, holiday_name) VALUES ('2024-03-01', '삼일절');
INSERT INTO holidays (holiday_date, holiday_name) VALUES ('2024-05-05', '어린이날');
INSERT INTO holidays (holiday_date, holiday_name) VALUES ('2024-06-06', '현충일');
INSERT INTO holidays (holiday_date, holiday_name) VALUES ('2024-08-15', '광복절');
INSERT INTO holidays (holiday_date, holiday_name) VALUES ('2024-10-03', '개천절');
INSERT INTO holidays (holiday_date, holiday_name) VALUES ('2024-10-09', '한글날');
INSERT INTO holidays (holiday_date, holiday_name) VALUES ('2024-12-25', '기독탄신일');
