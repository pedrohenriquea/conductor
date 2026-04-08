package io.github.conductor.diagram;

/**
 * Visual shape types for nodes in a workflow diagram.
 */
public enum NodeType {

    /** Start node (stadium/rounded shape). */
    START,

    /** End node (stadium/rounded shape). */
    END,

    /** Regular step node (rectangle). */
    STEP,

    /** Condition/decision node (diamond/rhombus). */
    CONDITION,

    /** Fork node for parallel execution. */
    FORK,

    /** Join node after parallel execution. */
    JOIN
}
