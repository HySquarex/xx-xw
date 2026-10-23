package com.xx.i18n.framework.i18n.response.core;

import com.fasterxml.jackson.databind.BeanDescription;
import com.fasterxml.jackson.databind.JavaType;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.introspect.BeanPropertyDefinition;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import com.xx.i18n.framework.i18n.response.annotation.I18nField;
import java.lang.reflect.Array;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Map;

/**
 * 沿对象与序列化后的 JSON 同步遍历，收集注解字段的回填位置。
 * 使用 Jackson 属性定义，使字段改名、继承字段和被忽略字段与实际 JSON 保持一致。
 */
public class AnnotationPathCollector {

    private final ObjectMapper mapper;

    /**
     * 创建字段收集器。
     *
     * @param mapper MVC 使用的 JSON 映射器
     */
    public AnnotationPathCollector(ObjectMapper mapper) {
        this.mapper = mapper;
    }

    /**
     * 从可序列化响应中收集待翻译字段，遍历以有限的 JSON 树为边界。
     *
     * @param body 原始响应对象，只读取不修改
     * @param root 响应 JSON 副本
     * @return 待翻译文本及其回填位置
     */
    public List<TextSlot> collect(Object body, JsonNode root) {
        List<TextSlot> slots = new ArrayList<>();
        walk(body, root, slots);
        return slots;
    }

    /**
     * 遍历包装对象、嵌套 DTO、集合、数组及字符串键 Map。
     *
     * @param value 当前 Java 对象
     * @param node 对应的 JSON 节点
     * @param slots 累积的待译位置
     */
    private void walk(Object value, JsonNode node, List<TextSlot> slots) {
        // 合法性判断,value或者node为空或者node已经是一个值节点，就不用往下走了
        if (value == null || node == null || node.isValueNode()) {
            return;
        }
        // 节点是数组，对应 list\set\array情况
        if (node.isArray()) {
            // 如果node是数组，判断原始对象是否是集合，如果是，遍历集合，找到子集对象和子node,进行递归调用
            if (value instanceof Collection<?> collection) {
                int index = 0;
                for (Object element : collection) {
                    walk(element, node.get(index++), slots);
                }
            } else if (value.getClass().isArray()) {
                // 数组，不同的遍历方式，但是处理逻辑是一样的
                for (int index = 0; index < Array.getLength(value); index++) {
                    walk(Array.get(value, index), node.get(index), slots);
                }
            }
            return;
        }
        // value是map，此时node应该是ObjectNode
        if (value instanceof Map<?, ?> map) {
            // 遍历Map 进行子集的处理
            for (Map.Entry<?, ?> entry : map.entrySet()) {
                walk(entry.getValue(), node.get(String.valueOf(entry.getKey())), slots);
            }
            return;
        }

        // 其他情况，当作普通对象逐个检查属性
        // 根据class类型转成JavaType类型描述
        JavaType javaType = mapper.constructType(value.getClass());
        // 让 Jackson 按序列化配置分析这个类型
        BeanDescription beanDescription = mapper.getSerializationConfig().introspect(javaType);
        // 取得 Jackson 识别到的属性定义，并遍历，这里可以处理@jsonProperty定义的属性别名，直接使用java反射有可能拿不到
        for (BeanPropertyDefinition property : beanDescription.findProperties()) {
            JsonNode child = node.get(property.getName());
            if (child == null) {
                continue;
            }
            // 如果属性上有对应注解
            if (property.getField() != null && property.getField().hasAnnotation(I18nField.class)) {
                collectText((ObjectNode) node, property.getName(), child, slots);
                continue;
            }
            // 没有注解的属性，会继续往它里面继续找
            // 可以理解为“读取这个属性值的工具”，可能对应 getter，也可能对应字段。
            var accessor = property.getAccessor();
            if (accessor != null) {
                //用于调整反射访问权限，让访问器能够读取相应成员；具体仍受运行环境的访问规则约束。
                accessor.fixAccess(true);
                //accessor.getValue(value)
                //从当前 Java 对象中读出这个属性的实际值。
                walk(accessor.getValue(value), child, slots);
            }
        }
    }

    /**
     * 收集已标注字段中的字符串及字符串数组元素，数值和空值保持原样。
     *
     * @param parent 字段所在 JSON 对象
     * @param name 序列化后的属性名
     * @param child 字段值
     * @param slots 累积的待译位置
     */
    private void collectText(ObjectNode parent, String name, JsonNode child, List<TextSlot> slots) {
        // 普通文本，直接添加到slots中，后面的lambda是一个consumer,惰性执行，传入的是一个翻译之后的文本
        if (child.isTextual()) {
            slots.add(new TextSlot(child.textValue(), translated -> parent.put(name, translated)));
        } else if (child.isArray()) {
            // 如果是数组，遍历数据放入
            ArrayNode array = (ArrayNode) child;
            for (int index = 0; index < array.size(); index++) {
                if (array.get(index).isTextual()) {
                    int position = index;
                    slots.add(new TextSlot(array.get(index).textValue(), translated -> array.set(position,
                            parent.textNode(translated))));
                }
            }
        }
    }
}
