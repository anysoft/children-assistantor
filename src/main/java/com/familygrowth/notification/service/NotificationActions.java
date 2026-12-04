package com.familygrowth.notification.service;
import com.familygrowth.notification.domain.NotificationTypes.Action;
public final class NotificationActions {
 private NotificationActions(){}
 public static String target(Action action,Long child){if(action==null||child==null||action==Action.OPEN_INBOX||action==Action.OPEN_REPORT)return "/app/notifications";return "/app/children/"+child+"/"+switch(action){case OPEN_PICKUP->"pickup";case OPEN_COURSE->"courses";case OPEN_DAILY->"daily";case OPEN_GROWTH->"growth";case OPEN_NUTRITION->"nutrition";case OPEN_SLEEP->"sleep";case OPEN_ACTIVITY->"activity";case OPEN_PREVENTIVE->"preventive-care";case OPEN_DEVELOPMENT->"development";case OPEN_HEALTH,OPEN_MEDICAL->"alerts";default->throw new IllegalArgumentException("Unknown action");};}
}
