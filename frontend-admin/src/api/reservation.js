import request from './request'

export const getReservations = (params) => request.get('/reservations', { params })
export const reserveBook = (data) => request.post('/reservations', data)
export const cancelReservation = (id) => request.delete(`/reservations/${id}`)
export const fulfillReservation = (id) => request.put(`/reservations/${id}/fulfill`)
