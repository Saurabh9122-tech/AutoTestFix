interface Props {
  title: string
  description: string
}

export default function Placeholder({ title, description }: Props) {
  return (
    <>
      <h1>{title}</h1>
      <p className="subtitle">{description}</p>
      <div className="card">
        <span className="badge warn">Planned</span>
        <p>This screen is built in the next part of Module 8.</p>
      </div>
    </>
  )
}