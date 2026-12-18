package com.beshe.dorm.annotation;

import com.beshe.dorm.common.Menu;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

@Target({ElementType.METHOD, ElementType.TYPE})
@Retention(RetentionPolicy.RUNTIME)
public @interface RequireMenu {
    /** 任一菜单即可。方法声明优先于类声明。 */
    Menu[] value();
    /** 仅在同一菜单内存在身份限制的操作上使用。 */
    int[] roles() default {};
}
