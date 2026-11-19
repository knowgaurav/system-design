from collections import OrderedDict

from design_youtube.models import ContentObject

objects: OrderedDict[str, ContentObject] = OrderedDict()


def read_object(key: str) -> ContentObject | None:
    if key in objects:
        objects.move_to_end(key)
    return objects.get(key)


def write_object(key: str, content: ContentObject) -> None:
    objects[key] = content
    objects.move_to_end(key)
    if len(objects) > 64:
        objects.popitem(last=False)
