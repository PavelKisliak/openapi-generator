package org.openapitools.codegen.languages;

import io.swagger.v3.oas.models.media.ArraySchema;
import io.swagger.v3.oas.models.media.Schema;
import org.openapitools.codegen.*;
import io.swagger.models.properties.ArrayProperty;
import io.swagger.models.properties.MapProperty;
import io.swagger.models.properties.Property;
import io.swagger.models.parameters.Parameter;

import java.io.File;
import java.util.*;

import org.apache.commons.lang3.StringUtils;

import org.openapitools.codegen.model.ModelsMap;
import org.openapitools.codegen.utils.ModelUtils;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class CppBitSerializerClientCodegen extends AbstractCppCodegen implements CodegenConfig {
    public static final String PROJECT_NAME = "projectName";

    private final Logger LOGGER = LoggerFactory.getLogger(CppBitSerializerClientCodegen.class);

    public CodegenType getTag() {
        return CodegenType.CLIENT;
    }

    public String getName() {
        return "cpp-bitserializer";
    }

    public String getHelp() {
        return "C++ client/models generator with advanced validation based on BitSerializer";
    }

    public CppBitSerializerClientCodegen() {
        super();

        outputFolder = "generated-code" + File.separator + "cpp-bitserializer";
        modelTemplateFiles.put("model-header.mustache", ".h");
        apiTemplateFiles.put("api-header.mustache", ".h");
        apiTemplateFiles.put("api-source.mustache", ".cpp");
        embeddedTemplateDir = templateDir = "cpp-bitserializer";
        apiPackage = "apis";
        modelPackage = "models";
        supportingFiles.add(new SupportingFile("README.mustache", "", "README.md"));
        supportsInheritance = true;
        supportsMultipleInheritance = true;

        // Built-in C++ types (only which do not require headers)
        languageSpecificPrimitives = new HashSet<>(Arrays.asList("bool", "char", "short", "int", "long", "float", "double"));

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

        importMapping.put("int32_t", "#include <cstdint>");
        importMapping.put("int64_t", "#include <cstdint>");
        importMapping.put("std::vector", "#include <vector>");
        importMapping.put("std::map", "#include <map>");
        importMapping.put("std::set", "#include <set>");
        importMapping.put("std::string", "#include <string>");
        importMapping.put("std::chrono::system_clock::time_point", "#include <chrono>");
    }

//    @Override
//    public String apiFileFolder() {
        // Генерируем в include/<serviceName>/api/
//        return outputFolder + "/include/" + apiPackage().replace('.', '/');
//    }

//    @Override
//    public String modelFileFolder() {
        // Генерируем в include/<serviceName>/models/
//        return outputFolder + "/include/" + modelPackage().replace('.', '/');
//    }

    private String serviceName = "service";

    @Override
    public void processOpts() {
        super.processOpts();

        // Получаем имя сервиса из спецификации
        if (openAPI != null && openAPI.getInfo() != null && openAPI.getInfo().getTitle() != null) {
            serviceName = sanitizeName(openAPI.getInfo().getTitle());
        }

        // Устанавливаем пакеты БЕЗ префикса "include/"
  //      setModelPackage(serviceName + "/models");
//        setApiPackage(serviceName + "/api");

        //additionalProperties.put("modelNamespace", modelPackage.replaceAll("\\.", "::").replace("/", "::"));
        //additionalProperties.put("apiNamespace", apiPackage.replaceAll("\\.", "::").replace("/", "::"));
        additionalProperties.put("modelNamespace", modelPackage.replaceAll("\\.", "::"));
        additionalProperties.put("apiNamespace", apiPackage.replaceAll("\\.", "::"));

        // Добавляем контекст для шаблонов
        additionalProperties.put("serviceName", serviceName);

        // CMakeLists для моделей (в директории исходников)
        //supportingFiles.add(new SupportingFile(
        //        "cmake/models-cmakelists.mustache",
        //        "src/" + serviceName + "/models",
        //        "CMakeLists.txt"
        //));

        supportingFiles.add(new SupportingFile("CMakeLists.txt.mustache", "", "CMakeLists.txt"));

        // Определяем, что генерируется
        boolean hasModels = openAPI != null && openAPI.getComponents() != null
                && openAPI.getComponents().getSchemas() != null
                && !openAPI.getComponents().getSchemas().isEmpty();

        boolean hasApis = openAPI != null && openAPI.getPaths() != null
                && !openAPI.getPaths().isEmpty();

        // Добавляем в контекст шаблонов
        additionalProperties.put("hasModels", hasModels);
        additionalProperties.put("hasApis", hasApis);
    }

    /**
     * Optional - OpenAPI type conversion.  This is used to map OpenAPI types in a `Property` into
     * either language specific types via `typeMapping` or into complex models if there is not a mapping.
     *
     * @return a string value of the type or complex model for this property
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
            LOGGER.warn("Unsupported type '{}' in field `{}`", openAPIType, p.getName());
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

        String folder = modelPackage().replace("::", File.separator);
        if (!folder.isEmpty()) {
            folder += "/";
        }

        return "#include \"" + folder + name + ".h\"";
    }

    @Override
    public String toDefaultValue(Schema p) {
//        return formatNumericLiteral(p.getType(), p.getDefault());


        var defaultVal = p.getDefault();
        if (defaultVal != null)
        {
            if (ModelUtils.isBooleanSchema(p)) {
                return p.getDefault().toString();
            }
            else if (ModelUtils.isShortSchema(p)) {
                return defaultVal + (ModelUtils.isUnsignedIntegerSchema(p) ? "U" : "");
            }
            else if (ModelUtils.isLongSchema(p)) {
                return defaultVal + (ModelUtils.isUnsignedLongSchema(p) ? "ULL" : "LL");
            }
            else if (ModelUtils.isNumberSchema(p)) {
                String defaultStr = p.getDefault().toString();
                if (ModelUtils.isFloatSchema(p)) {
                    return defaultVal + (defaultStr.indexOf('.') < 0 ? ".f" : "f");
                }
                return defaultStr;
            }
            else if (ModelUtils.isStringSchema(p)) {
                return "\"" + defaultVal + "\"";
            }
            else if (ModelUtils.isDateSchema(p)) {
                return "std::chrono::system_clock::time_point()";
            }
            else if (ModelUtils.isDateTimeSchema(p)) {
                return "std::chrono::system_clock::time_point()";
            }
            else if (ModelUtils.isEnumSchema(p)) {
                return ModelUtils.getType(p) + "::" + p.getDefault().toString();
            }

            LOGGER.warn("Skip setting default value for type '{}' ", ModelUtils.getType(p));
        }
        // Return `null` if the default value is not set or type is unknown
        return null;
    }

    @Override
    public Map<String, ModelsMap> postProcessAllModels(Map<String, ModelsMap> allModels) {
        allModels = super.postProcessAllModels(allModels);
        for (ModelsMap modelMap : allModels.values()) {
            for (var model : modelMap.getModels()) {
                CodegenModel codegenModel = model.getModel();
                for (CodegenProperty var : codegenModel.vars) {
                    boolean isSupported = !var.isAnyType && !var.isFreeFormObject;
                    if (!isSupported) {
                        LOGGER.warn("Skip property `{}` due to not supported type '{}'", var.getName(), var.getDataType());
                    }
                    var.vendorExtensions.put("x-is-supported", isSupported);
                    var.vendorExtensions.put("x-post-processors", getValidatorsAndRefiners(var));
                }
            }
        }

        //System.out.println("DEBUG MODELS: " + io.swagger.v3.core.util.Json.pretty(allModels));
        return allModels;
    }

    private String getValidatorsAndRefiners(CodegenProperty property) {
        List<String> validatorsRefiners = new ArrayList<>();

        if (property.required) {
            validatorsRefiners.add("Required()");
        }
        else if (property.defaultValue != null) {
            validatorsRefiners.add("Fallback(" + property.defaultValue + ")");
        }

        if (property.minimum != null) {
            //String threshold = property.minimum;
            String threshold = formatNumericLiteral(property.dataType, property.minimum);
            validatorsRefiners.add(String.format(Locale.ENGLISH, property.exclusiveMinimum ? "GreaterThan(%s)" : "GreaterThanOrEqual(%s)", threshold));
        }
        if (property.maximum != null) {
            //String threshold = property.maximum;
            String threshold = formatNumericLiteral(property.dataType, property.maximum);
            validatorsRefiners.add(String.format(Locale.ENGLISH, property.exclusiveMaximum ? "LessThan(%s)" : "LessThanOrEqual(%s)", threshold));
        }

        if (property.getMultipleOf() != null) {
            validatorsRefiners.add(String.format(Locale.ENGLISH, "MultipleOf(%s)", property.getMultipleOf()));
        }

        if (property.minItems != null) {
            validatorsRefiners.add(String.format(Locale.ENGLISH, "MinSize(%s)", property.minItems));
        }
        if (property.maxItems != null) {
            validatorsRefiners.add(String.format(Locale.ENGLISH, "MaxSize(%s)", property.maxItems));
        }

        if (property.isEmail) {
            validatorsRefiners.add("Email()");
        }

        if (property.isUuid) {
            validatorsRefiners.add("Uuid()");
        }

        return validatorsRefiners.isEmpty() ? null : String.join(", ", validatorsRefiners);
    }

    /**
     * Generates a properly suffixed C++ literal.
     *
     * @param dataType Target C++ data type (e.g., "uint64_t", "int64_t", "float")
     * @param value Numeric value from OpenAPI schema (can be Integer, Long, Double, Float, BigDecimal)
     * @return Properly formatted C++ literal with correct suffix
     */
    private String formatNumericLiteral(String dataType, Object value) {
        if (value == null) {
            return "";
        }

        // Convert to string representation without scientific notation when possible
        String valueStr;
        if (value instanceof Double || value instanceof Float) {
            double d = ((Number) value).doubleValue();
            // Avoid scientific notation for reasonable values
            if (Math.abs(d) < 1e7 && Math.abs(d) > 1e-4) {
                valueStr = String.format(Locale.ENGLISH, "%.10f", d).replaceAll("0*$", "").replaceAll("\\.$", "");
            } else {
                valueStr = value.toString();
            }
        } else {
            valueStr = value.toString();
        }

        // Apply appropriate suffix based on target C++ type
        if ("uint64_t".equals(dataType)) {
            return valueStr + "ULL";
        } else if ("int64_t".equals(dataType)) {
            return valueStr + "LL";
        } else if ("uint32_t".equals(dataType)) {
            return valueStr + "U";
        } else if ("float".equals(dataType)) {
            return valueStr + "f";
        } else if ("double".equals(dataType)) {
            // Ensure it's treated as double, not float
            if (!valueStr.contains(".") && !valueStr.toLowerCase(Locale.ENGLISH).contains("e")) {
                return valueStr + ".0";
            }
            return valueStr;
        } else if ("long".equals(dataType)) {
            // Handle long type (platform-dependent, but typically 32-bit on Windows, 64-bit on Linux)
            try {
                long val = ((Number) value).longValue();
                if (val > Integer.MAX_VALUE || val < Integer.MIN_VALUE) {
                    return valueStr + "LL";
                }
            } catch (NumberFormatException | ClassCastException e) {
                // Keep original if conversion fails
            }
            return valueStr;
        }

        // For int, short, char, bool, etc. - no suffix needed
        return valueStr;
    }
}
