"""Weekly meal workflows. Only the backend selects dishes and evaluates safety."""
import argparse
import datetime as dt
import json
from pathlib import Path
from zoneinfo import ZoneInfo
from care import CareError, connection, envelope

BASE = "/api/v1/agent/business"
CHILD = BASE + "/children/{childId}/meal-plans"


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("action", choices=["generate-weekly-breakfast", "import-school-lunch",
                        "generate-weekly-dinner", "regenerate-meal", "get-weekly-meal-plan"])
    parser.add_argument("--child", required=True)
    parser.add_argument("--timezone", required=True, help="Child or family IANA timezone")
    parser.add_argument("--date", type=dt.date.fromisoformat)
    parser.add_argument("--menu", type=Path, help="JSON school import request")
    parser.add_argument("--meal", choices=["BREAKFAST", "LUNCH", "DINNER"], default="DINNER")
    parser.add_argument("--plan-dinners", action="store_true", help="After successful school import, generate dinners")
    parser.add_argument("--changed-date", type=dt.date.fromisoformat, help="Only regenerate this date after school menu revision")
    parser.add_argument("--allow-missing-lunch", action="store_true")
    parser.add_argument("--revision", default="1")
    parser.add_argument("--dry-run", action="store_true")
    args = parser.parse_args()
    if not args.child.isdecimal():
        raise CareError("Invalid child ID")
    day = args.date or dt.datetime.now(ZoneInfo(args.timezone)).date()
    monday = day - dt.timedelta(days=day.weekday())
    if args.action == "generate-weekly-breakfast" and not args.date:
        monday += dt.timedelta(days=7)
    sunday = monday + dt.timedelta(days=6)
    client = connection()
    info, ops = client.discover()

    def invoke(method, template, values, body=None):
        if method + " " + template not in ops:
            raise CareError("未授权操作：" + template)
        if not info["accountWide"] and args.child not in map(str, info["childIds"]):
            raise CareError("儿童不在授权范围内")
        raw = json.dumps(body, ensure_ascii=False).encode() if body is not None else None
        key = f"{args.action}:{args.child}:{day if args.action=='regenerate-meal' else monday}:{args.meal}:{args.revision}"
        return envelope(client.request(method, template.format(**values), raw, "application/json" if raw else None, key if raw else None)[1])

    values = {"childId": args.child}
    if args.action == "import-school-lunch":
        if not args.menu:
            return {"status": "WAITING_FOR_SCHOOL_MENU"}
        body = json.loads(args.menu.read_text(encoding="utf-8"))
        if not body.get("days") or any(m["mealType"] != "LUNCH" for d in body["days"] for m in d["meals"]):
            raise CareError("请提供学校午餐")
        body.update(startDate=str(monday), endDate=str(sunday), dryRun=args.dry_run)
        result = invoke("POST", CHILD + "/import-school-menu", values, body)
        review = any(result.get(k) for k in ("unmatchedItems","ambiguousItems","allergyConflicts","unknownAllergenItems","skippedMeals"))
        imported={"status": "REVIEW_REQUIRED" if review else "PREVIEW" if args.dry_run else "IMPORTED", "result": result}
        if not args.plan_dinners or review or args.dry_run or not result.get("importedMeals"):
            return imported
        if args.changed_date and str(args.changed_date) not in [d["date"] for d in body["days"]]:
            raise CareError("变更日期未出现在导入数据中")
        args.action = "regenerate-meal" if args.changed_date else "generate-weekly-dinner"
        args.meal = "DINNER"
        if args.changed_date:
            args.date = day = args.changed_date
    if args.action in ("get-weekly-meal-plan", "generate-weekly-dinner"):
        template = CHILD + "/week"
        if "GET " + template not in ops:
            raise CareError("需要授权查看一周菜单")
        week = envelope(client.request("GET",template.format(**values)+"?startDate="+str(monday))[1])
        if args.action == "get-weekly-meal-plan":
            return week
        lunches = {d["day"]["planDate"] for p in week for d in p["days"] for m in d["meals"]
                   if m["meal"]["mealType"]=="LUNCH" and m["meal"].get("sourceType")=="SCHOOL_MENU"
                   and m["items"] and all(i.get("remark")=="SAFE" for i in m["items"])}
        if not args.allow_missing_lunch and any(str(monday+dt.timedelta(days=n)) not in lunches for n in range(5)):
            return {"status":"WAITING_FOR_SCHOOL_MENU"}
    partial = args.action == "regenerate-meal"
    if partial and not args.date:
        raise CareError("局部生成必须指定 --date")
    meal = args.meal if partial else "BREAKFAST" if args.action.endswith("breakfast") else "DINNER"
    return invoke("POST", CHILD+"/generate", values, {
        "startDate": str(day if partial else monday), "endDate": str(day if partial else sunday),
        "mealTypes": [meal], "dryRun": args.dry_run, "overwriteExistingGeneratedMeals": partial})


if __name__ == "__main__":
    try:
        print(json.dumps(main(), ensure_ascii=False, indent=2))
    except (ValueError, OSError, CareError) as error:
        raise SystemExit(str(error))
