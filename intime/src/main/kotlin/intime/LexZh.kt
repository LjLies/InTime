// SPDX-FileCopyrightText: 2026 LjL
// SPDX-License-Identifier: GPL-3.0-or-later

package intime

import intime.Lexicons.daypod
import intime.Lexicons.hol
import intime.Lexicons.pod
import intime.Lexicons.qty
import intime.Lexicons.unit

/** Mandarin (simplified and the common traditional forms). Keys are single characters joined by spaces. */
object LexZh {
    fun build(lx: Lex) = with(lx) {
        fun a(t: T, vararg w: String) = add(t, *w)
        add(S(T.DAYREL, 0), "今天", "今日", "今儿", "今个", "今儿个", "当天")
        add(S(T.DAYREL, 1), "明天", "明日", "明儿", "明个", "明儿个", "明天", "翌日", "第二天")
        add(S(T.DAYREL, 2), "后天", "後天", "后日", "厚天", "候天")
        add(S(T.DAYREL, 3), "大后天", "大後天")
        add(S(T.DAYREL, -1), "昨天", "前天", "昨晚", "昨日")
        daypod(0, Pod.MORNING, "今早", "今天早上", "今晨", "今天上午")
        daypod(0, Pod.EVENING, "今晚", "今天晚上", "今儿晚上", "今夜")
        daypod(0, Pod.NIGHT, "今天夜里", "今天半夜")
        daypod(1, Pod.MORNING, "明早", "明晨", "明天一早", "明儿一早", "明天早上", "明一早")
        daypod(1, Pod.EVENING, "明晚", "明天晚上", "明夜")
        pod(Pod.MORNING, "早上", "早晨", "上午", "清晨", "一早", "早", "早晨", "凌晨", "大清早", "一大早", "早饭",
            "吃早饭", "早餐", "晨", "朝")
        pod(Pod.AFTERNOON, "下午", "午后", "午饭后", "吃完午饭", "下半天", "后晌")
        pod(Pod.EVENING, "晚上", "傍晚", "晚", "晚饭", "吃晚饭", "晚餐", "下班后", "下班", "黄昏", "晚间", "晚饭时")
        pod(Pod.NIGHT, "夜里", "夜间", "深夜", "半夜", "夜晚", "睡前", "睡觉前", "晚饭后", "夜", "晚上睡前")
        pod(Pod.NOON, "中午", "午饭", "吃午饭", "午餐", "正午", "晌午", "午休", "中饭", "午饭时")
        pod(Pod.MIDNIGHT, "午夜", "半夜十二点", "零点", "凌晨十二点", "子夜")
        add(T.HOURW, "中午", "午夜", "正午")
        add(T.OCLOCK, "点", "点钟", "时", "點", "點鐘", "点整", "整")
        add(T.SHARP, "整", "准时", "正")
        unit(Un.MIN, "分钟", "分", "分鐘")
        unit(Un.HOUR, "小时", "钟头", "小時", "鐘頭", "钟")
        unit(Un.DAY, "天", "日")
        unit(Un.WEEK, "星期", "周", "礼拜", "禮拜", "週")
        unit(Un.MONTH, "个月", "個月")
        unit(Un.YEAR, "年")
        unit(Un.SEC, "秒", "秒钟")
        add(T.MONTHUNIT_ZH, "月")
        add(T.DAYUNIT_ZH, "日", "号", "號")
        add(T.GE, "个", "個")
        add(T.HALF, "半")
        add(T.KE, "刻")
        qty(Un.MIN, 15, "一刻钟", "一刻鐘")
        qty(Un.MIN, 45, "三刻钟", "三刻鐘")
        qty(Un.MIN, 30, "半小时", "半个小时", "半个钟头", "半個小時", "半个钟", "半钟头", "半小時")
        qty(Un.HOUR, 24, "一整天")
        a(T.IN_POST, "后", "以后", "之后", "過後", "过后", "後", "以後", "之後", "后再", "后提醒")
        a(T.IN_PRE, "过", "再过", "過", "再過", "等")
        a(T.AFTER, "后", "以后", "之后", "後")
        a(T.BEFORE, "前", "之前", "以前")
        a(T.IN_ADVANCE, "提前", "提早")
        add(S(T.WEEKDAY, 1), "星期一", "周一", "礼拜一", "週一", "禮拜一")
        add(S(T.WEEKDAY, 2), "星期二", "周二", "礼拜二", "週二", "禮拜二")
        add(S(T.WEEKDAY, 3), "星期三", "周三", "礼拜三", "週三", "禮拜三")
        add(S(T.WEEKDAY, 4), "星期四", "周四", "礼拜四", "週四", "禮拜四")
        add(S(T.WEEKDAY, 5), "星期五", "周五", "礼拜五", "週五", "禮拜五")
        add(S(T.WEEKDAY, 6), "星期六", "周六", "礼拜六", "週六", "禮拜六")
        add(S(T.WEEKDAY, 7), "星期天", "星期日", "周日", "礼拜天", "礼拜日", "週日", "周天", "禮拜天")
        a(T.WEEKEND, "周末", "週末", "礼拜天礼拜六")
        a(T.NEXT, "下", "下个", "下一个", "下一", "下個", "next")
        a(T.AFTERNEXT, "下下", "下下个", "下下個")
        a(T.THIS, "这", "这个", "本", "這", "這個", "今")
        a(T.LAST, "上", "上个", "上個")
        hol(1225, "圣诞节", "圣诞", "聖誕節", "圣诞节当天")
        hol(1224, "平安夜")
        hol(101, "元旦", "新年", "元旦节")
        hol(1231, "跨年", "跨年夜", "新年前夜")
        hol(214, "情人节", "西方情人节")
        hol(1001, "国庆节", "国庆", "國慶")
        hol(501, "劳动节", "五一劳动节", "五一节")
        hol(601, "儿童节", "六一儿童节")
        hol(308, "妇女节", "三八妇女节")
        hol(1031, "万圣节", "万圣夜")
        hol(Hol.CNY, "春节", "春節", "大年初一", "过年", "农历新年")
        hol(Hol.CNY_EVE, "除夕", "大年三十", "年三十", "除夕夜")
        hol(Hol.LANTERN, "元宵节", "元宵")
        hol(Hol.MID_AUTUMN, "中秋节", "中秋")
        hol(Hol.DRAGON_BOAT, "端午节", "端午")
        hol(Hol.QINGMING, "清明节", "清明")
        hol(Hol.MOTHERS_DAY, "母亲节")
        hol(Hol.FATHERS_DAY_US, "父亲节")
        hol(Hol.THANKSGIVING, "感恩节")
        hol(Hol.EASTER, "复活节")
        a(T.UNTIL, "到", "直到", "一直到", "截止到", "截至", "截止")
        a(T.TORANGE, "到", "至", "-", "~")
        a(T.FROM, "从", "自", "由", "從")
        a(T.BETWEEN, "在")
        a(T.FOR, "持续", "持续了", "用", "花", "要", "共")
        a(T.SAMETIME, "这个时候", "这个时间", "同一时间", "同样的时间", "这时候", "同一时刻", "这个点", "现在这个时候",
            "这会儿", "同一个时间", "相同时间", "这时", "这个钟点")
        a(T.AROUND, "大概", "大约", "差不多", "约", "大概在", "大约在", "将近", "快")
        a(T.ABOUTNUM, "大概", "大约", "差不多", "约", "将近", "快")
        a(T.APPROX, "左右", "前后", "上下", "多")
        a(T.CHA, "差")
        a(T.REMIND, "提醒", "叫我", "记得", "别忘了", "提醒我", "叫醒我", "通知我", "告诉我", "闹钟")
        a(T.AT, "在", "于", "到时", "定在", "的")
        a(T.NOW, "现在", "马上", "立刻", "立即")
        a(T.LATER, "一会儿", "待会儿", "等会儿", "一会", "待会", "等会", "改天", "过几天", "回头", "以后再说",
            "有空", "迟些", "晚些", "稍后", "晚点")
        a(T.ENDOF, "底", "末")
        a(T.FEW, "几")
        a(T.COUPLE, "两三", "一两", "俩")
        a(T.OR, "或", "或者")
        a(T.THE, "的")
        a(T.AND, "零", "又")
        a(T.MONTHREL, "下个月", "下月")
        a(T.VOID, "每", "每天", "前天", "昨天", "了", "已经", "刚才")
        a(T.EARLY, "早")
        a(T.CLAUSE, "因为", "所以")
        a(T.CORRECT, "不", "不对", "不是", "改成", "哦不", "算了", "应该是", "改到", "改为", "换成", "我是说", "不不")
    }

    private const val DIG = "零〇一二两兩三四五六七八九十百"

    fun isNumeral(c: Char) = DIG.indexOf(c) >= 0

    /** Value of a Chinese numeral run like 二十五, 十二, 两, 一百二十; -1 if malformed. */
    fun value(s: String): Int {
        fun d(c: Char) = when (c) {
            '零', '〇' -> 0; '一' -> 1; '二', '两', '兩' -> 2; '三' -> 3; '四' -> 4; '五' -> 5
            '六' -> 6; '七' -> 7; '八' -> 8; '九' -> 9; else -> -1
        }
        if (s.isEmpty()) return -1
        var total = 0
        var cur = 0
        var i = 0
        var sawUnit = false
        while (i < s.length) {
            val c = s[i]
            when (c) {
                '十' -> { total += (if (cur == 0) 1 else cur) * 10; cur = 0; sawUnit = true }
                '百' -> { total += (if (cur == 0) 1 else cur) * 100; cur = 0; sawUnit = true }
                else -> {
                    val v = d(c)
                    if (v < 0) return -1
                    if (!sawUnit && i > 0 && s[i - 1] != '零' && s[i - 1] != '〇') cur = cur * 10 + v else cur = v
                }
            }
            i++
        }
        return total + cur
    }
}
