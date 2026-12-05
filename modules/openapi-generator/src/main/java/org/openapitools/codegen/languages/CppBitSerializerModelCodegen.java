package org.openapitools.codegen.languages;

import io.swagger.v3.oas.models.media.Schema;
import org.apache.commons.lang3.StringUtils;
import org.openapitools.codegen.*;
import org.openapitools.codegen.model.ModelMap;
import org.openapitools.codegen.model.ModelsMap;
import org.openapitools.codegen.utils.CamelizeOption;
import org.openapitools.codegen.utils.ModelUtils;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.*;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Model generation for the `cpp-bitserializer` family.
 *
 * <p>Keeps the shared model type mapping, the nullable/optional field policy,
 * the required/default validator wiring and the model header includes. Output
 * configuration and API/client generation stay on the concrete generator.</p>
 */
public abstract class CppBitSerializerModelCodegen extends AbstractCppCodegen {
    public static final String OPTIONAL_STRATEGY = "optionalStrategy";
    public static final String OPTIONAL_STRATEGY_NO_DEFAULT = "noDefault";

    protected static final String BIT_SERIALIZER_UMBRELLA = "#include \"bitserializer/bit_serializer.h\"";
    protected static final String BIT_SERIALIZER_ENUM = "#include \"bitserializer/conversion_detail/convert_enum.h\"";

    protected final Logger LOGGER = LoggerFactory.getLogger(getClass());

    protected CppBitSerializerModelCodegen() {
        super();

        modelTemplateFiles.put("model-header.mustache", ".h");
        embeddedTemplateDir = templateDir = "cpp-bitserializer";
        modelPackage = "models";
        supportsInheritance = true;
        supportsMultipleInheritance = true;

        // Public struct fields use lowerCamelCase instead of the AbstractCppCodegen default.
        variableNameFirstCharacterUppercase = false;

        // Only options that actually affect this generator are exposed.
        cliOptions.clear();
        addOption(CodegenConstants.MODEL_PACKAGE, "C++ namespace for models.", modelPackage);
        addOption(RESERVED_WORD_PREFIX_OPTION, RESERVED_WORD_PREFIX_DESC, reservedWordPrefix);
        addOption(VARIABLE_NAME_FIRST_CHARACTER_UPPERCASE_OPTION,
                VARIABLE_NAME_FIRST_CHARACTER_UPPERCASE_DESC,
                Boolean.toString(variableNameFirstCharacterUppercase));
        addOption(OPTIONAL_STRATEGY,
                "Strategy for non-required fields without a default value: noDefault",
                OPTIONAL_STRATEGY_NO_DEFAULT);

        // Built-in C++ types (only which do not require headers)
        languageSpecificPrimitives = new HashSet<>(Arrays.asList(
                "bool", "char", "short", "int", "long", "float", "double"));

        // Type mappings
        typeMapping.clear();
        typeMapping.put("string", "std::string");
        typeMapping.put("boolean", "bool");
        typeMapping.put("integer", "int32_t");
        typeMapping.put("long", "int64_t");
        typeMapping.put("float", "float");
        typeMapping.put("double", "double");
        typeMapping.put("number", "double");
        typeMapping.put("date", "std::chrono::system_clock::time_point");
        typeMapping.put("DateTime", "std::chrono::system_clock::time_point");
        typeMapping.put("date-time", "std::chrono::system_clock::time_point");
        typeMapping.put("array", "std::vector");
        typeMapping.put("set", "std::set");
        typeMapping.put("map", "std::map");
        typeMapping.put("file", "std::string");
        typeMapping.put("binary", "std::vector<uint8_t>");
        typeMapping.put("ByteArray", "std::vector<uint8_t>");
        typeMapping.put("UUID", "std::string");
        typeMapping.put("URI", "std::string");

        importMapping.put("int8_t", "#include <cstdint>");
        importMapping.put("uint8_t", "#include <cstdint>");
        importMapping.put("int16_t", "#include <cstdint>");
        importMapping.put("uint16_t", "#include <cstdint>");
        importMapping.put("int32_t", "#include <cstdint>");
        importMapping.put("uint32_t", "#include <cstdint>");
        importMapping.put("int64_t", "#include <cstdint>");
        importMapping.put("uint64_t", "#include <cstdint>");
        importMapping.put("std::string", "#include <string>");
        importMapping.put("std::vector", "#include <vector>");
        importMapping.put("std::map", "#include <map>");
        importMapping.put("std::set", "#include <set>");
        importMapping.put("std::optional", "#include <optional>");
        importMapping.put("std::shared_ptr", "#include <memory>");
        importMapping.put("std::unique_ptr", "#include <memory>");
        importMapping.put("std::variant", "#include <variant>");
        importMapping.put("std::chrono::system_clock::time_point", "#include <chrono>");
    }

    @Override
    public void processOpts() {
        super.processOpts();

        String optionalStrategy = additionalProperties.containsKey(OPTIONAL_STRATEGY)
                ? additionalProperties.get(OPTIONAL_STRATEGY).toString()
                : OPTIONAL_STRATEGY_NO_DEFAULT;
        if (!OPTIONAL_STRATEGY_NO_DEFAULT.equals(optionalStrategy)) {
            throw new IllegalArgumentException("Unsupported value of '" + OPTIONAL_STRATEGY + "': "
                    + optionalStrategy + ". Supported value: " + OPTIONAL_STRATEGY_NO_DEFAULT);
        }
        additionalProperties.put(OPTIONAL_STRATEGY, optionalStrategy);

        additionalProperties.put("modelNamespace", modelPackage.replaceAll("\\.", "::"));
    }

    @Override
    public String toVarName(String name) {
        if (nameMapping.containsKey(name)) {
            return nameMapping.get(name);
        }
        if (isReservedWord(name) || name.matches("^\\d.*")) {
            return escapeReservedWord(name);
        }
        String result = org.openapitools.codegen.utils.StringUtils.camelize(name, CamelizeOption.LOWERCASE_FIRST_LETTER);
        if (isReservedWord(result) || result.matches("^\\d.*")) {
            result = escapeReservedWord(result);
        }
        return sanitizeName(result);
    }

    @Override
    public String toEnumDefaultValue(String value, String datatype) {
        return datatype + "::" + value;
    }

    /**
     * Maps an OpenAPI type to a C++ type via {@link #typeMapping}; unmapped
     * non-primitive names are treated as model references.
     *
     * @return C++ type or model name for the property
     * @see io.swagger.v3.oas.models.media.Schema
     */
    @Override
    public String getSchemaType(Schema p) {
        String openAPIType = super.getSchemaType(p);
        String type;
        if (typeMapping.containsKey(openAPIType)) {
            type = typeMapping.get(openAPIType);
            if (languageSpecificPrimitives.contains(type)) {
                return toModelName(type);
            }
        } else {
            // Model references and other non-primitive types have no mapping entry.
            LOGGER.debug("Type '{}' is treated as a model reference in field `{}`", openAPIType, p.getName());
            type = openAPIType;
        }
        return toModelName(type);
    }

    @Override
    public String getTypeDeclaration(Schema p) {
        String openAPIType = getSchemaType(p);

        if (ModelUtils.isArraySchema(p)) {
            return getSchemaType(p) + "<" + getTypeDeclaration(ModelUtils.getSchemaItems(p)) + ">";
        }
        if (ModelUtils.isMapSchema(p)) {
            return getSchemaType(p) + "<std::string, " + getTypeDeclaration(ModelUtils.getAdditionalProperties(p)) + ">";
        }
        if (languageSpecificPrimitives.contains(openAPIType)) {
            return toModelName(openAPIType);
        }
        return openAPIType;
    }

    @Override
    public String toModelImport(String name) {
        if (importMapping.containsKey(name)) {
            return importMapping.get(name);
        }

        String folder = modelPackage().replace('.', '/');
        if (!folder.isEmpty()) {
            folder += "/";
        }

        return "#include \"" + folder + name + ".h\"";
    }

    @Override
    public String toDefaultValue(Schema p) {
        Object defaultVal = p.getDefault();
        if (defaultVal == null) {
            return null;
        }

        if (ModelUtils.isBooleanSchema(p)) {
            return defaultVal.toString();
        }
        if (ModelUtils.isIntegerSchema(p) || ModelUtils.isNumberSchema(p)) {
            return formatNumericLiteral(getSchemaType(p), defaultVal);
        }
        if (ModelUtils.isStringSchema(p)) {
            return "\"" + escapeText(defaultVal.toString()) + "\"";
        }
        if (ModelUtils.isDateSchema(p) || ModelUtils.isDateTimeSchema(p)) {
            return "std::chrono::system_clock::time_point()";
        }

        LOGGER.warn("Skip setting default value for type '{}'", ModelUtils.getType(p));
        return null;
    }

    @Override
    public Map<String, ModelsMap> postProcessAllModels(Map<String, ModelsMap> allModels) {
        allModels = super.postProcessAllModels(allModels);

        Set<String> allModelNames = new HashSet<>();
        for (ModelsMap modelMap : allModels.values()) {
            for (ModelMap modelEntry : modelMap.getModels()) {
                allModelNames.add(modelEntry.getModel().classname);
            }
        }

        for (ModelsMap modelMap : allModels.values()) {
            for (ModelMap modelEntry : modelMap.getModels()) {
                CodegenModel codegenModel = modelEntry.getModel();

                SortedSet<String> systemIncludes = new TreeSet<>();
                SortedSet<String> bitSerializerIncludes = new TreeSet<>();
                SortedSet<String> modelIncludes = new TreeSet<>();

                boolean usesEnum = codegenModel.isEnum;

                if (codegenModel.vars != null) {
                    for (CodegenProperty var : codegenModel.vars) {
                        boolean isSupported = !var.isAnyType && !var.isFreeFormObject;
                        var.vendorExtensions.put("x-is-supported", isSupported);
                        if (!isSupported) {
                            LOGGER.warn("Skip property `{}` due to not supported type '{}'", var.getName(), var.getDataType());
                            continue;
                        }

                        applyOptionalPolicy(var);

                        String fieldType = (String) var.vendorExtensions.get("x-cpp-field-type");
                        collectTypeIncludes(fieldType, allModelNames, codegenModel.classname,
                                systemIncludes, bitSerializerIncludes, modelIncludes);

                        if (var.isEnum) {
                            usesEnum = true;
                        }

                        var.vendorExtensions.put("x-cpp-validators", getValidatorsAndRefiners(var));
                    }
                }

                if (codegenModel.parent != null) {
                    modelIncludes.add(toModelImport(codegenModel.parent));
                }
                if (codegenModel.interfaces != null) {
                    for (String iface : codegenModel.interfaces) {
                        modelIncludes.add(toModelImport(iface));
                    }
                }

                // Every generated model may contain KeyValue()/Validate() calls and a
                // `using namespace BitSerializer;` directive, so the umbrella header is always needed.
                bitSerializerIncludes.add(BIT_SERIALIZER_UMBRELLA);
                if (usesEnum) {
                    bitSerializerIncludes.add(BIT_SERIALIZER_ENUM);
                }

                Set<String> imports = new LinkedHashSet<>();
                imports.addAll(systemIncludes);
                imports.addAll(bitSerializerIncludes);
                imports.addAll(modelIncludes);
                codegenModel.imports = imports;
            }
        }

        return allModels;
    }

    /**
     * Applies the C++ representation policy for OpenAPI presence and nullability:
     * <ul>
     *     <li>required and not nullable: {@code T}, value-initialized, validated with {@code Required()}</li>
     *     <li>not required with a default: {@code T} initialized with the default, refined with {@code Fallback()}</li>
     *     <li>not required without a default: {@code std::optional<T>}, the key is omitted when empty</li>
     *     <li>nullable: {@code std::optional<T>} regardless of {@code required}; an empty value is written as {@code null}</li>
     * </ul>
     */
    private void applyOptionalPolicy(CodegenProperty var) {
        boolean required = Boolean.TRUE.equals(var.required);
        boolean nullable = Boolean.TRUE.equals(var.isNullable);
        boolean hasDefault = var.defaultValue != null;

        String rawType = var.datatypeWithEnum != null ? var.datatypeWithEnum : var.dataType;
        boolean useOptional = nullable || (!required && !hasDefault);
        boolean omitIfNull = !required && !nullable && !hasDefault;

        String fieldType = useOptional ? "std::optional<" + rawType + ">" : rawType;
        var.vendorExtensions.put("x-cpp-field-type", fieldType);
        var.vendorExtensions.put("x-cpp-omit-if-null", omitIfNull);

        String initializer;
        if (useOptional) {
            initializer = "";
        } else if (hasDefault) {
            initializer = " = " + var.defaultValue;
        } else {
            initializer = "{}";
        }
        var.vendorExtensions.put("x-cpp-initializer", initializer);
        var.vendorExtensions.put("x-cpp-inline-enum", var.isEnum);
        var.vendorExtensions.put("x-cpp-enum-name", var.enumName);
    }

    private void collectTypeIncludes(String type, Set<String> allModelNames, String selfName,
                                     Set<String> systemIncludes, Set<String> bitSerializerIncludes,
                                     Set<String> modelIncludes) {
        if (StringUtils.isEmpty(type)) {
            return;
        }

        if (type.contains("std::optional")) {
            systemIncludes.add("#include <optional>");
            bitSerializerIncludes.add("#include \"bitserializer/types/std/optional.h\"");
        }
        if (type.contains("std::vector")) {
            systemIncludes.add("#include <vector>");
            bitSerializerIncludes.add("#include \"bitserializer/types/std/vector.h\"");
        }
        if (type.contains("std::map")) {
            systemIncludes.add("#include <map>");
            bitSerializerIncludes.add("#include \"bitserializer/types/std/map.h\"");
        }
        if (type.contains("std::set")) {
            systemIncludes.add("#include <set>");
            bitSerializerIncludes.add("#include \"bitserializer/types/std/set.h\"");
        }
        if (type.contains("std::chrono")) {
            systemIncludes.add("#include <chrono>");
            bitSerializerIncludes.add("#include \"bitserializer/types/std/chrono.h\"");
        }
        if (type.contains("std::shared_ptr") || type.contains("std::unique_ptr")) {
            systemIncludes.add("#include <memory>");
            bitSerializerIncludes.add("#include \"bitserializer/types/std/memory.h\"");
        }
        if (type.contains("std::variant")) {
            systemIncludes.add("#include <variant>");
            bitSerializerIncludes.add("#include \"bitserializer/types/std/variant.h\"");
        }
        if (type.contains("std::string")) {
            systemIncludes.add("#include <string>");
        }
        if (type.matches(".*\\b(u?int(8|16|32|64)_t)\\b.*")) {
            systemIncludes.add("#include <cstdint>");
        }

        for (String modelName : allModelNames) {
            if (modelName.equals(selfName)) {
                continue;
            }
            Matcher matcher = Pattern.compile("\\b" + Pattern.quote(modelName) + "\\b").matcher(type);
            if (matcher.find()) {
                modelIncludes.add(toModelImport(modelName));
            }
        }
    }

    private String getValidatorsAndRefiners(CodegenProperty property) {
        List<String> validatorsRefiners = new ArrayList<>();

        boolean required = Boolean.TRUE.equals(property.required);
        boolean nullable = Boolean.TRUE.equals(property.isNullable);

        if (required && !nullable) {
            validatorsRefiners.add("Validate::Required()");
        } else if (!required && property.defaultValue != null) {
            validatorsRefiners.add("Refine::Fallback(" + property.defaultValue + ")");
        }

        if (property.minimum != null) {
            String threshold = formatNumericLiteral(property.dataType, property.minimum);
            validatorsRefiners.add(String.format(Locale.ENGLISH,
                    property.exclusiveMinimum ? "Validate::GreaterThan(%s)" : "Validate::GreaterThanOrEqual(%s)", threshold));
        }
        if (property.maximum != null) {
            String threshold = formatNumericLiteral(property.dataType, property.maximum);
            validatorsRefiners.add(String.format(Locale.ENGLISH,
                    property.exclusiveMaximum ? "Validate::LessThan(%s)" : "Validate::LessThanOrEqual(%s)", threshold));
        }

        if (property.getMultipleOf() != null) {
            validatorsRefiners.add(String.format(Locale.ENGLISH, "Validate::MultipleOf(%s)", property.getMultipleOf()));
        }

        if (property.minItems != null) {
            validatorsRefiners.add(String.format(Locale.ENGLISH, "Validate::MinSize(%s)", property.minItems));
        }
        if (property.maxItems != null) {
            validatorsRefiners.add(String.format(Locale.ENGLISH, "Validate::MaxSize(%s)", property.maxItems));
        }

        if (property.isEmail) {
            validatorsRefiners.add("Validate::Email()");
        }

        if (property.isUuid) {
            validatorsRefiners.add("Validate::Uuid()");
        }

        return validatorsRefiners.isEmpty() ? null : String.join(", ", validatorsRefiners);
    }

    /**
     * Generates a properly suffixed C++ literal.
     *
     * @param dataType Target C++ data type (e.g., "uint64_t", "int64_t", "float")
     * @param value    Numeric value from an OpenAPI schema (Integer, Long, Double, Float, BigDecimal)
     * @return Properly formatted C++ literal with the correct suffix
     */
    private String formatNumericLiteral(String dataType, Object value) {
        if (value == null) {
            return "";
        }

        String valueStr;
        if (value instanceof Double || value instanceof Float) {
            double d = ((Number) value).doubleValue();
            if (Math.abs(d) < 1e7 && Math.abs(d) > 1e-4) {
                valueStr = String.format(Locale.ENGLISH, "%.10f", d).replaceAll("0*$", "").replaceAll("\\.$", "");
            } else {
                valueStr = value.toString();
            }
        } else {
            valueStr = value.toString();
        }

        if ("uint64_t".equals(dataType)) {
            return valueStr + "ULL";
        } else if ("int64_t".equals(dataType)) {
            return valueStr + "LL";
        } else if ("uint32_t".equals(dataType)) {
            return valueStr + "U";
        } else if ("float".equals(dataType)) {
            return valueStr + "f";
        } else if ("double".equals(dataType)) {
            if (!valueStr.contains(".") && !valueStr.toLowerCase(Locale.ENGLISH).contains("e")) {
                return valueStr + ".0";
            }
            return valueStr;
        }

        return valueStr;
    }
}
