add_executable(model_roundtrip_test model_roundtrip_test.cpp)

target_link_libraries(model_roundtrip_test
    PRIVATE
        CppBitSerializerPetstoreClient::models
        BitSerializer::json-archive
)

add_test(NAME model_roundtrip COMMAND model_roundtrip_test)
