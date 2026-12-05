package org.openapitools.codegen.cpp.bitserializer;

import org.openapitools.codegen.DefaultGenerator;
import org.openapitools.codegen.config.CodegenConfigurator;
import org.testng.annotations.Test;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.testng.Assert.assertFalse;
import static org.testng.Assert.assertTrue;

public class CppBitSerializerClientCodegenModelTest {

    private Path generatePetstoreModels(String prefix) throws IOException {
        Path testOutputRoot = Files.createDirectories(Path.of("target"));
        Path outputDir = Files.createTempDirectory(testOutputRoot, prefix);

        CodegenConfigurator configurator = new CodegenConfigurator()
                .setGeneratorName("cpp-bitserializer")
                .setInputSpec("src/test/resources/3_0/petstore.yaml")
                .setOutputDir(outputDir.toString())
                .addGlobalProperty("models", "")
                .addGlobalProperty("supportingFiles", "");
        new DefaultGenerator().opts(configurator.toClientOptInput()).generate();
        return outputDir;
    }

    @Test
    public void generatesNullableAwareModels() throws IOException {
        Path outputDir = generatePetstoreModels("cpp-bitserializer-models");
        String petHeader = Files.readString(outputDir.resolve(Path.of("models", "Pet.h")));

        assertTrue(petHeader.contains("#pragma once"));
        assertTrue(petHeader.contains("#include \"bitserializer/bit_serializer.h\""));
        assertTrue(petHeader.contains("#include \"bitserializer/conversion_detail/convert_enum.h\""));
        assertTrue(petHeader.contains("#include \"bitserializer/types/std/optional.h\""));
        assertTrue(petHeader.contains("#include \"bitserializer/types/std/vector.h\""));
        assertTrue(petHeader.contains("#include \"models/Category.h\""));
        assertTrue(petHeader.contains("#include \"models/Tag.h\""));

        // lowerCamelCase public struct fields.
        assertTrue(petHeader.contains("std::optional<int64_t> id;"));
        assertTrue(petHeader.contains("std::string name{};"));
        assertTrue(petHeader.contains("std::vector<std::string> photoUrls{};"));
        assertFalse(petHeader.contains(" PhotoUrls;"));

        // Non-required fields are optional and their key is omitted when empty.
        assertTrue(petHeader.contains("std::optional<std::vector<Tag>> tags;"));
        assertTrue(petHeader.contains("KeyValue(\"tags\", OmitIfNull(value.tags))"));
        assertTrue(petHeader.contains("KeyValue(\"id\", OmitIfNull(value.id))"));

        // Required fields are validated and always written.
        assertTrue(petHeader.contains("KeyValue(\"name\", value.name, Validate::Required())"));
        assertTrue(petHeader.contains("KeyValue(\"photoUrls\", value.photoUrls, Validate::Required())"));

        // Inline enum is generated as a nested enum with BitSerializer registration.
        assertTrue(petHeader.contains("enum class StatusEnum"));
        assertTrue(petHeader.contains("std::optional<StatusEnum> status;"));
        assertTrue(petHeader.contains("{ Pet::StatusEnum::AVAILABLE, \"available\" }"));
    }

    @Test
    public void appliesDefaultValuePolicy() throws IOException {
        Path outputDir = generatePetstoreModels("cpp-bitserializer-defaults");
        String orderHeader = Files.readString(outputDir.resolve(Path.of("models", "Order.h")));

        // A non-required field with a default value stays a value type with Fallback().
        assertTrue(orderHeader.contains("bool complete = false;"));
        assertTrue(orderHeader.contains("Refine::Fallback(false)"));
        assertFalse(orderHeader.contains("std::optional<bool> complete"));
    }

    @Test
    public void appliesNullableAndOptionalPolicy() throws IOException {
        Path testOutputRoot = Files.createDirectories(Path.of("target"));
        Path outputDir = Files.createTempDirectory(testOutputRoot, "cpp-bitserializer-nullable");

        CodegenConfigurator configurator = new CodegenConfigurator()
                .setGeneratorName("cpp-bitserializer")
                .setInputSpec("src/test/resources/3_0/cpp-bitserializer/nullable-model.yaml")
                .setOutputDir(outputDir.toString())
                .addGlobalProperty("models", "")
                .addGlobalProperty("supportingFiles", "");
        new DefaultGenerator().opts(configurator.toClientOptInput()).generate();

        String header = Files.readString(outputDir.resolve(Path.of("models", "Example.h")));

        // Required and not nullable: a value type with Required().
        assertTrue(header.contains("std::string requiredValue{};"));
        assertTrue(header.contains("KeyValue(\"requiredValue\", value.requiredValue, Validate::Required())"));

        // Required and nullable: std::optional without Required(), the key is always written.
        assertTrue(header.contains("std::optional<std::string> requiredNullable;"));
        assertTrue(header.contains("KeyValue(\"requiredNullable\", value.requiredNullable)"));
        assertFalse(header.contains("OmitIfNull(value.requiredNullable)"));

        // A required field keeps Required() even when a default is present.
        assertTrue(header.contains("int32_t requiredWithDefault = 7;"));
        assertTrue(header.contains("Validate::Required()"));

        // Not required and not nullable: optional and the key is omitted when empty.
        assertTrue(header.contains("std::optional<std::string> optionalValue;"));
        assertTrue(header.contains("KeyValue(\"optionalValue\", OmitIfNull(value.optionalValue))"));

        // Not required and nullable: optional, but null must be written explicitly.
        assertTrue(header.contains("std::optional<std::string> optionalNullable;"));
        assertTrue(header.contains("KeyValue(\"optionalNullable\", value.optionalNullable)"));
        assertFalse(header.contains("OmitIfNull(value.optionalNullable)"));

        // Not required with a default: a value type with Fallback().
        assertTrue(header.contains("int32_t optionalWithDefault = 42;"));
        assertTrue(header.contains("Refine::Fallback(42)"));
        assertFalse(header.contains("std::optional<int32_t> optionalWithDefault"));
    }
}
