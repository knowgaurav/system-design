"""Experiment: naive positions vs Operational Transformation on concurrent edits (chapter section 6.1).

Both sides get the same seeded pairs of concurrent operations. A pair is resolved when
both sites, applying the two operations in opposite orders, end with the same document.
"""

import random

from design_google_docs.models import Operation, OperationType
from design_google_docs.operational_transformation import apply_operation, transform_operation

SEED = 7
PAIR_COUNT = 500
START_TEXT = "ABCDEFGH"


def random_operation(random_source: random.Random) -> Operation:
    if random_source.random() < 0.5:
        position = random_source.randint(0, len(START_TEXT))
        return Operation(type=OperationType.INSERT, position=position, content=random_source.choice("xyz"))
    position = random_source.randint(0, len(START_TEXT) - 1)
    return Operation(type=OperationType.DELETE, position=position)


def site_results(first: Operation, second: Operation, use_transformation: bool) -> tuple[str, str]:
    first_site = apply_operation(START_TEXT, first)
    second_site = apply_operation(START_TEXT, second)
    second_after_first = second
    first_after_second = first
    if use_transformation:
        second_after_first = transform_operation(second, first, earlier_goes_first=True)
        first_after_second = transform_operation(first, second, earlier_goes_first=False)
    return apply_operation(first_site, second_after_first), apply_operation(second_site, first_after_second)


def count_converged_pairs(use_transformation: bool) -> int:
    random_source = random.Random(SEED)
    converged = 0
    for _ in range(PAIR_COUNT):
        first = random_operation(random_source)
        second = random_operation(random_source)
        first_result, second_result = site_results(first, second, use_transformation)
        if first_result == second_result:
            converged += 1
    return converged


def main() -> None:
    naive = count_converged_pairs(use_transformation=False)
    transformed = count_converged_pairs(use_transformation=True)
    print("| Metric | Before: naive positions | After: OT |")
    print("|---|---|---|")
    print(f"| Seed / concurrent pairs | {SEED} / {PAIR_COUNT} | {SEED} / {PAIR_COUNT} |")
    print(f"| Pairs where both sites converge | {naive}/{PAIR_COUNT} | {transformed}/{PAIR_COUNT} |")
    print(f"| Pairs where the sites diverge | {PAIR_COUNT - naive} | {PAIR_COUNT - transformed} |")


if __name__ == "__main__":
    main()
