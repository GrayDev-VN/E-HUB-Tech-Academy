import "./CourseArtwork.css";
import { useId } from "react";

const artwork = {
  microservices: {
    title: "Event-driven architecture",
    subtitle: "SERVICES · EVENTS · DATA",
    color: "#365be0",
    nodes: ["API Gateway", "Order Service", "Kafka", "Payment", "Database"],
    dark: true,
  },
  devops: {
    title: "Build. Ship. Deploy.",
    subtitle: "CONTAINER DELIVERY PIPELINE",
    color: "#138c8d",
    nodes: ["Source", "CI / CD", "Registry", "Kubernetes", "Monitoring"],
  },
  ai: {
    title: "Connected intelligence",
    subtitle: "RETRIEVAL AUGMENTED GENERATION",
    color: "#7b5cce",
    nodes: ["Question", "Embedding", "Vector DB", "LLM", "Response"],
  },
  aws: {
    title: "Designed for the cloud",
    subtitle: "SCALABLE CLOUD ARCHITECTURE",
    color: "#ba7c22",
    nodes: ["Users", "Load Balancer", "Compute", "Storage", "Database"],
  },
};

export default function CourseArtwork({ variant }) {
  const id = useId();
  const theme = artwork[variant] ?? artwork.microservices;
  const text = theme.dark ? "#cad9f2" : "#53677e";
  const coordinates = [
    [32, 78],
    [157, 78],
    [282, 78],
    [94, 135],
    [219, 135],
  ];
  return (
    <svg className="course-artwork" viewBox="0 0 400 200" role="img" aria-labelledby={id}>
      <title id={id}>{`Minh họa ${theme.title}`}</title>
      <rect width="400" height="200" fill={theme.dark ? "#11253d" : "#eef4fb"} />
      <circle cx="365" cy="20" r="110" fill={theme.color} opacity=".08" />
      <text x="24" y="28" fill={text} fontSize="8" letterSpacing="1.4" fontFamily="sans-serif">
        {theme.subtitle}
      </text>
      <text
        x="24"
        y="50"
        fill={theme.dark ? "#f0f5ff" : "#243b55"}
        fontSize="16"
        fontWeight="700"
        fontFamily="sans-serif"
      >
        {theme.title}
      </text>
      <g stroke={theme.color} strokeWidth="1.4" opacity=".6" fill="none">
        <path d="M120 96H157M245 96H282M326 114V153H307M201 114V153H182M76 114V153H94" />
      </g>
      {theme.nodes.map((node, index) => {
        const [x, y] = coordinates[index];
        return (
          <g key={node}>
            <rect
              x={x}
              y={y}
              width="88"
              height="36"
              rx="6"
              fill={theme.dark ? "#192f4b" : "white"}
              stroke={theme.dark ? "#345170" : "#d5e1ef"}
            />
            <rect
              x={x + 9}
              y={y + 12}
              width="12"
              height="12"
              rx="3"
              fill={theme.color}
              opacity=".8"
            />
            <text
              x={x + 29}
              y={y + 22}
              fill={text}
              fontSize="7.5"
              fontWeight="600"
              fontFamily="sans-serif"
            >
              {node}
            </text>
          </g>
        );
      })}
      <text
        x="24"
        y="186"
        fill={text}
        fontSize="7"
        opacity=".65"
        letterSpacing="1"
        fontFamily="sans-serif"
      >
        E-HUB TECH ACADEMY · COURSE PREVIEW
      </text>
    </svg>
  );
}
