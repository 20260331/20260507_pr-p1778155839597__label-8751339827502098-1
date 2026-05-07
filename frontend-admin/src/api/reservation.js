import request from './request'

export const createReservation = (data) => request.post('/reservations', data)
export const cancelReservation = (id) => request.delete(`/reservations/${id}`)
export const getReservations = (params) => request.get('/reservations', { params })
export const getBookReservationStatus = (bookId) => request.get(`/reservations/book/${bookId}`)
export const getNotifications = () => request.get('/reservations/notifications')
export const markNotificationRead = (id) => request.put(`/reservations/notifications/${id}/read`)
