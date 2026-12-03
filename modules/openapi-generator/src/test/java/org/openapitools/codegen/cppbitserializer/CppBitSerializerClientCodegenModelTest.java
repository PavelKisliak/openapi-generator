package org.openapitools.codegen.cpp.bitserializer;

import org.openapitools.codegen.*;
import org.openapitools.codegen.languages.CppBitSerializerClientCodegen;
import io.swagger.models.*;
import io.swagger.models.properties.*;

import org.testng.Assert;
import org.testng.annotations.Test;

@SuppressWarnings("static-method")
public class CppBitSerializerClientCodegenModelTest {

    @Test(description = "convert a simple java model")
    public void simpleModelTest() {
        final Model model = new ModelImpl()
                .description("a sample model")
                .property("id", new LongProperty())
                .property("name", new StringProperty())
                .required("id")
                .required("name");
        final DefaultCodegen codegen = new CppBitSerializerClientCodegen();

        // TODO: Complete this test.
        //Assert.fail("Not implemented.");
    }

}

