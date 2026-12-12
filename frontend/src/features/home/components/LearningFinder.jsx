import { useState } from "react";
import { CircleCheck, Compass } from "lucide-react";

const questions = [
  {
    title: "Bạn muốn khám phá chủ đề nào?",
    choices: [
      { value: "backend", label: "Backend & Microservices" },
      { value: "cloud", label: "Cloud & DevOps" },
      { value: "ai", label: "AI & Dữ liệu" },
    ],
  },
  {
    title: "Bạn muốn bắt đầu với mức học phí nào?",
    choices: [
      { value: "all", label: "Xem tất cả lựa chọn" },
      { value: "free", label: "Ưu tiên khóa học miễn phí" },
      { value: "paid", label: "Khám phá các khóa có học phí" },
    ],
  },
];

export default function LearningFinder({ onApply }) {
  const [step, setStep] = useState(0);
  const [answers, setAnswers] = useState(["", ""]);
  const question = questions[step];

  function choose(value) {
    setAnswers((previous) => previous.map((answer, index) => (index === step ? value : answer)));
  }

  function next(event) {
    event.preventDefault();
    if (!answers[step]) return;
    if (step === 0) setStep(1);
    else onApply({ category: answers[0], priceType: answers[1] });
  }

  return (
    <section className="home-finder-section" id="goi-y" aria-labelledby="finder-heading">
      <div className="home-container">
        <div className="home-finder" data-reveal="">
          <div className="home-finder-copy">
            <span className="home-finder-badge">
              <Compass size={15} aria-hidden="true" /> Tìm điểm bắt đầu
            </span>
            <h2 id="finder-heading">Bạn muốn bắt đầu từ đâu trên hành trình công nghệ?</h2>
            <p>
              Chọn chủ đề bạn quan tâm và mức học phí phù hợp. Khám phá khóa học bằng những lựa chọn
              đơn giản của chính bạn.
            </p>
            <div className="home-finder-benefits">
              <span>
                <CircleCheck size={14} />
                Không cần đăng nhập
              </span>
              <span>
                <CircleCheck size={14} />
                Hai lựa chọn ngắn gọn
              </span>
            </div>
          </div>
          <form className="home-finder-form" onSubmit={next}>
            <div className="home-finder-progress">
              <span>Bước {step + 1} / 2</span>
              <span aria-hidden="true">
                <i className="is-active" />
                <i className={step === 1 ? "is-active" : ""} />
              </span>
            </div>
            <fieldset key={step}>
              <legend>{question.title}</legend>
              {question.choices.map(({ value, label }) => (
                <label key={value} className={answers[step] === value ? "is-selected" : ""}>
                  <span>{label}</span>
                  <input
                    type="radio"
                    name={`finder-step-${step}`}
                    value={value}
                    checked={answers[step] === value}
                    onChange={() => choose(value)}
                    required
                  />
                </label>
              ))}
            </fieldset>
            <div className="home-finder-actions">
              {step === 1 && (
                <button className="home-text-button" type="button" onClick={() => setStep(0)}>
                  Quay lại
                </button>
              )}
              <button
                className="home-button home-button-primary"
                type="submit"
                disabled={!answers[step]}
              >
                {step === 0 ? "Tiếp tục" : "Xem khóa học phù hợp"}
              </button>
            </div>
          </form>
        </div>
      </div>
    </section>
  );
}
