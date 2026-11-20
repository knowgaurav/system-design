"""Operational Transformation for single-character edits (chapter section 6.1)."""

from design_google_docs.models import Operation, OperationType

NOOP = Operation(type=OperationType.NOOP)


def apply_operation(content: str, operation: Operation) -> str:
    before = content[: operation.position]
    after = content[operation.position :]
    if operation.type == OperationType.INSERT:
        return before + operation.content + after
    if operation.type == OperationType.DELETE:
        return before + after[1:]
    if operation.type == OperationType.REPLACE_ALL:
        return operation.content
    return content


def transform_operation(operation: Operation, earlier: Operation, earlier_goes_first: bool) -> Operation:
    if operation.type in (OperationType.REPLACE_ALL, OperationType.NOOP):
        return operation
    if earlier.type == OperationType.REPLACE_ALL:
        return NOOP
    if earlier.type == OperationType.INSERT:
        return shift_past_earlier_insert(operation, earlier, earlier_goes_first)
    if earlier.type == OperationType.DELETE:
        return shift_past_earlier_delete(operation, earlier)
    return operation


def shift_past_earlier_insert(operation: Operation, earlier: Operation, earlier_goes_first: bool) -> Operation:
    if earlier.position > operation.position:
        return operation
    is_tie = earlier.position == operation.position
    if is_tie and operation.type == OperationType.INSERT and not earlier_goes_first:
        return operation
    shifted_position = operation.position + len(earlier.content)
    return operation.model_copy(update={"position": shifted_position})


def shift_past_earlier_delete(operation: Operation, earlier: Operation) -> Operation:
    if earlier.position > operation.position:
        return operation
    if earlier.position < operation.position:
        return operation.model_copy(update={"position": operation.position - 1})
    if operation.type == OperationType.DELETE:
        return NOOP
    return operation
