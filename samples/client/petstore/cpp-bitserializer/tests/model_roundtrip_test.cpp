#include <cstdlib>
#include <exception>
#include <iostream>
#include <string>

#include "bitserializer/bit_serializer.h"
#include "bitserializer/json_archive.h"

#include "models/Category.h"
#include "models/Order.h"
#include "models/Pet.h"
#include "models/Tag.h"

namespace
{
	int gFailures = 0;

	void Check(bool condition, const char* message)
	{
		if (!condition)
		{
			++gFailures;
			std::cerr << "FAILED: " << message << '\n';
		}
	}
}

int main()
{
	using BitSerializer::Json::JsonArchive;

	models::Pet pet;
	pet.name = "doggie";
	pet.photoUrls.emplace_back("http://example.com/photo");
	pet.id = 10;

	models::Category category;
	category.id = 1;
	category.name = "Dogs";
	pet.category = category;

	models::Tag tag;
	tag.id = 5;
	tag.name = "cute";
	pet.tags.emplace();
	pet.tags->push_back(tag);

	pet.status = models::Pet::StatusEnum::AVAILABLE;

	const std::string json = BitSerializer::SaveObject<JsonArchive>(pet);
	std::cout << json << '\n';

	Check(json.find("\"name\":\"doggie\"") != std::string::npos, "required name is written");
	Check(json.find("\"status\":\"available\"") != std::string::npos, "inline enum is written by its OpenAPI value");
	Check(json.find("\"category\"") != std::string::npos, "nested model is written");

	models::Pet loaded;
	BitSerializer::LoadObject<JsonArchive>(loaded, json);

	Check(loaded.name == pet.name, "required string round-trips");
	Check(loaded.photoUrls.size() == 1 && loaded.photoUrls.front() == "http://example.com/photo", "required array round-trips");
	Check(loaded.id.has_value() && *loaded.id == 10, "optional scalar round-trips");
	Check(loaded.category.has_value() && loaded.category->name == "Dogs", "optional nested model round-trips");
	Check(loaded.tags.has_value() && loaded.tags->size() == 1 && loaded.tags->front().name == "cute", "optional array round-trips");
	Check(loaded.status.has_value() && *loaded.status == models::Pet::StatusEnum::AVAILABLE, "inline enum round-trips");

	models::Pet minimal;
	minimal.name = "minimal";
	minimal.photoUrls.emplace_back("url");
	const std::string minimalJson = BitSerializer::SaveObject<JsonArchive>(minimal);

	Check(minimalJson.find("\"category\"") == std::string::npos, "empty optional model key is omitted");
	Check(minimalJson.find("\"tags\"") == std::string::npos, "empty optional array key is omitted");
	Check(minimalJson.find("\"status\"") == std::string::npos, "empty optional enum key is omitted");

	models::Order order;
	const std::string orderJson = BitSerializer::SaveObject<JsonArchive>(order);
	Check(orderJson.find("\"complete\":false") != std::string::npos, "field with a default value is always written");

	models::Order loadedOrder;
	BitSerializer::LoadObject<JsonArchive>(loadedOrder, std::string("{}"));
	Check(!loadedOrder.complete, "Refine::Fallback applies the default when the key is absent");

	models::Pet noName;
	noName.photoUrls.emplace_back("url");
	bool requiredFailed = false;
	try
	{
		BitSerializer::LoadObject<JsonArchive>(noName, std::string(R"({"photoUrls":["url"]})"));
	}
	catch (const std::exception&)
	{
		requiredFailed = true;
	}
	Check(requiredFailed, "Required() rejects a missing required field");

	if (gFailures != 0)
	{
		std::cerr << gFailures << " check(s) failed\n";
		return EXIT_FAILURE;
	}

	std::cout << "All checks passed\n";
	return EXIT_SUCCESS;
}
