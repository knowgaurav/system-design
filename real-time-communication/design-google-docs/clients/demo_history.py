"""Version history demo: snapshot plus replay, then restore as a new version (chapter section 6.2)."""

import asyncio

from documents_client import DocumentsClient
from editor_client import EditorClient
from scenario import open_documents, open_editor, start_trace

from design_google_docs.tracing import print_trace


async def type_characters(editor: EditorClient, characters: str) -> None:
    for position, character in enumerate(characters):
        await editor.insert(position, character)
        await editor.wait_for_version(position + 1)


async def show_past_version(alice: DocumentsClient, document_id: str, version: int) -> None:
    past = await alice.view_version(document_id, version)
    print(
        f"version {version} = {past.content!r}: snapshot {past.snapshot_version} + {past.replayed_operations} replayed"
    )


async def main() -> None:
    trace_context = start_trace("demo_history")
    async with open_documents("alice", trace_context) as alice:
        document_id = await alice.create_document("History")
        async with open_editor(alice, document_id, "1", trace_context) as editor:
            await type_characters(editor, "1234567")
            await show_past_version(alice, document_id, 7)
            await alice.restore_version(document_id, 2)
            await editor.wait_for_version(8)
            print(f"restore of version 2 became version 8: {editor.content!r}")
    print_trace(trace_context.trace_id)


if __name__ == "__main__":
    asyncio.run(main())
